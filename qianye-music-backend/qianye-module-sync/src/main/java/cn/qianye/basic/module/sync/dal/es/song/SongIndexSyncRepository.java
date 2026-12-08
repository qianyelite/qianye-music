package cn.qianye.basic.module.sync.dal.es.song;

import cn.qianye.basic.module.sync.config.SongIndexSyncProperties;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.ExpandWildcard;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.ReindexResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.IndexState;
import co.elastic.clients.json.JsonData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static cn.qianye.basic.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.qianye.basic.module.sync.enums.ErrorCodeConstants.SONG_INDEX_NAME_CONFLICT;

@Repository
@RequiredArgsConstructor
@Slf4j
public class SongIndexSyncRepository {

    private static final String MAPPING_PATH = "elasticsearch/song-index-mapping.json";
    private static final String INDEX_OWNER = "qianye-song-search";
    private static final int MAX_BULK_ATTEMPTS = 3;
    private static final String REINDEX_ALIAS_SUFFIX = "-write";

    private final ElasticsearchClient client;
    private final SongIndexSyncProperties properties;

    public void createIndex(String index) throws IOException {
        createIndex(index, null);
    }

    private void createIndex(String index, String writeAlias) throws IOException {
        try (InputStream mapping = new ClassPathResource(MAPPING_PATH).getInputStream()) {
            CreateIndexRequest.Builder request = new CreateIndexRequest.Builder().index(index).withJson(mapping);
            if (writeAlias != null) {
                request.aliases(writeAlias, alias -> alias.isWriteIndex(true));
            }
            if (!client.indices().create(request.build()).acknowledged()) {
                throw new IOException("ES 创建索引未确认: " + index);
            }
        }
    }

    /**
     * 检查正式索引名的归属，返回当前占用该名称的物理索引。
     */
    public String findReplaceableTarget() throws IOException {
        String index = properties.getIndexName();
        IndexState state = findIndex(index);
        if (state != null) {
            if (!isOwned(state) || !state.aliases().keySet().stream().allMatch(this::isReindexAlias)) {
                throw exception(SONG_INDEX_NAME_CONFLICT);
            }
            return index;
        }

        Set<String> targets = findAliasTargets(index);
        if (targets.isEmpty()) {
            if (client.indices().exists(request -> request.index(index)).value()) {
                throw exception(SONG_INDEX_NAME_CONFLICT);
            }
            return null;
        }
        if (targets.size() != 1) {
            throw exception(SONG_INDEX_NAME_CONFLICT);
        }
        String previousIndex = targets.iterator().next();
        IndexState previous = findIndex(previousIndex);
        if (!hasGeneratedName(previousIndex) || previous == null || !isOwned(previous)) {
            throw exception(SONG_INDEX_NAME_CONFLICT);
        }
        return previousIndex;
    }

    /**
     * 重建固定物理索引，让前一轮有但本轮缺失的歌曲从正式索引中移除。
     */
    public void replaceTarget(String source, long expectedCount) throws IOException {
        String index = properties.getIndexName();
        String currentIndex = findReplaceableTarget();
        if (index.equals(currentIndex)) {
            deleteIndex(index);
        } else if (currentIndex != null) {
            // 旧版别名占用正式名称，先解除指向，保留旧物理索引到发布成功。
            removeAlias(currentIndex, index);
        }

        // 复制仅写入本轮专用别名。若请求超时，下一轮重建后旧复制任务也无法写入新索引。
        String writeAlias = source + REINDEX_ALIAS_SUFFIX;
        createIndex(index, writeAlias);
        ReindexResponse copied = copyIndex(source, writeAlias);
        if (Boolean.TRUE.equals(copied.timedOut()) || !copied.failures().isEmpty()
                || !Long.valueOf(expectedCount).equals(copied.created())) {
            throw new IllegalStateException("ES 正式索引复制未完整完成: " + copied);
        }
        removeAlias(index, writeAlias);
    }

    /**
     * 创建 ES 复制任务并等待结果，使全量复制可跨越单个 HTTP 请求的读取超时。
     */
    private ReindexResponse copyIndex(String source, String writeAlias) throws IOException {
        String taskId = client.reindex(request -> request.source(from -> from.index(source))
                .dest(to -> to.index(writeAlias)).requireAlias(true).waitForCompletion(false)).task();
        if (taskId == null) {
            throw new IOException("ES 未返回歌曲索引复制任务编号");
        }
        log.info("歌曲索引复制开始 source={} destination={} taskId={}", source, writeAlias, taskId);
        var task = client.tasks().get(request -> request.taskId(taskId));
        while (!task.completed()) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("等待歌曲索引复制任务时中断: " + taskId, e);
            }
            task = client.tasks().get(request -> request.taskId(taskId));
        }
        if (task.error() != null) {
            throw new IllegalStateException("ES 歌曲索引复制任务失败 " + taskId + ": " + task.error());
        }
        if (task.response() == null) {
            throw new IOException("ES 未返回歌曲索引复制任务结果: " + taskId);
        }
        return task.response().deserialize(ReindexResponse._DESERIALIZER);
    }

    public Set<String> findManagedTemporaryIndices() throws IOException {
        String prefix = properties.getIndexName() + "-";
        Set<String> indices = new LinkedHashSet<>();
        client.indices().get(request -> request.index(prefix + "*").allowNoIndices(true).ignoreUnavailable(true)
                        .expandWildcards(ExpandWildcard.All))
                .result().forEach((name, state) -> {
                    if (hasGeneratedName(name) && isOwned(state)) {
                        indices.add(name);
                    }
                });
        return indices;
    }

    public void deleteInactiveIndex(String index) throws IOException {
        // 只删除本功能创建且没有别名引用的临时索引。
        if (!hasGeneratedName(index)) {
            throw new IOException("无效的歌曲临时索引名: " + index);
        }
        IndexState state = findIndex(index);
        if (state == null) {
            return;
        }
        if (!isOwned(state) || !state.aliases().isEmpty()) {
            throw new IOException("无法清理仍有引用或归属不明确的索引: " + index);
        }
        deleteIndex(index);
    }

    private Set<String> findAliasTargets(String alias) throws IOException {
        try {
            return client.indices().getAlias(request -> request.name(alias)).result().keySet();
        } catch (ElasticsearchException e) {
            if (e.status() == 404) {
                return Set.of();
            }
            throw e;
        }
    }

    private IndexState findIndex(String index) throws IOException {
        return client.indices().get(request -> request.index(index).allowNoIndices(true).ignoreUnavailable(true)
                        .expandWildcards(ExpandWildcard.All))
                .result().get(index);
    }

    private void removeAlias(String index, String alias) throws IOException {
        var response = client.indices().updateAliases(request -> request.actions(
                action -> action.remove(remove -> remove.index(index).alias(alias).mustExist(true))));
        if (!response.acknowledged() || findAliasTargets(alias).contains(index)) {
            throw new IOException("ES 移除索引别名未确认: " + alias);
        }
    }

    private void deleteIndex(String index) throws IOException {
        try {
            if (!client.indices().delete(request -> request.index(index)).acknowledged()) {
                throw new IOException("ES 删除索引未确认: " + index);
            }
        } catch (ElasticsearchException e) {
            if (e.status() != 404 || !"index_not_found_exception".equals(e.error().type())) {
                throw e;
            }
        }
    }

    public long refreshAndCount(String index) throws IOException {
        var refresh = client.indices().refresh(request -> request.index(index));
        Number refreshFailures = refresh.shards().failed();
        if (refreshFailures.longValue() != 0) {
            throw new IOException("ES 索引刷新存在失败分片: " + index);
        }
        var count = client.count(request -> request.index(index));
        Number countFailures = count.shards().failed();
        if (countFailures.longValue() != 0) {
            throw new IOException("ES 索引计数存在失败分片: " + index);
        }
        return count.count();
    }

    /**
     * 对临时错误重试失败项；整批响应丢失时，固定文档 ID 保证重发不会重复建文档。
     */
    public BatchResult writeBatch(String syncId, String index, List<SongIndexDocument> documents) {
        List<SongIndexDocument> pending = documents;
        int succeeded = 0;
        int failed = 0;
        for (int attempt = 1; attempt <= MAX_BULK_ATTEMPTS && !pending.isEmpty(); attempt++) {
            BulkResponse response;
            try {
                BulkRequest.Builder request = new BulkRequest.Builder().index(index);
                for (SongIndexDocument document : pending) {
                    request.operations(action -> action.index(item -> item.id(document.id().toString()).document(document)));
                }
                response = client.bulk(request.build());
                if (response.items().size() != pending.size()) {
                    throw new IOException("Bulk 返回项数与请求不一致");
                }
            } catch (IOException | ElasticsearchException e) {
                log.warn("歌曲索引 Bulk 请求失败 syncId={} index={} attempt={} ids={}",
                        syncId, index, attempt, pending.stream().map(SongIndexDocument::id).toList(), e);
                if (attempt == MAX_BULK_ATTEMPTS || e instanceof ElasticsearchException es && !retryable(es.status())
                        || !pauseBeforeRetry(attempt)) {
                    return new BatchResult(succeeded, failed + pending.size());
                }
                continue;
            }

            List<SongIndexDocument> retry = new ArrayList<>();
            for (int i = 0; i < pending.size(); i++) {
                BulkResponseItem item = response.items().get(i);
                if (item.error() == null && item.status() >= 200 && item.status() < 300) {
                    succeeded++;
                    continue;
                }
                Long id = pending.get(i).id();
                log.warn("歌曲索引 Bulk 写入失败 syncId={} index={} id={} attempt={} status={} reason={}",
                        syncId, index, id, attempt, item.status(), item.error() == null ? null : item.error().reason());
                if (attempt < MAX_BULK_ATTEMPTS && retryable(item.status())) {
                    retry.add(pending.get(i));
                } else {
                    failed++;
                }
            }
            // 永久失败已使本轮无法发布，剩余待重试项随本轮结束。
            if (failed != 0 || !retry.isEmpty() && !pauseBeforeRetry(attempt)) {
                return new BatchResult(succeeded, failed + retry.size());
            }
            pending = retry;
        }
        return new BatchResult(succeeded, failed);
    }

    private boolean hasGeneratedName(String index) {
        return index.matches(Pattern.quote(properties.getIndexName() + "-") + "[0-9]{13}-[a-f0-9]{32}");
    }

    private boolean isReindexAlias(String alias) {
        return alias.endsWith(REINDEX_ALIAS_SUFFIX)
                && hasGeneratedName(alias.substring(0, alias.length() - REINDEX_ALIAS_SUFFIX.length()));
    }

    private boolean isOwned(IndexState state) {
        if (state.mappings() == null) {
            return false;
        }
        JsonData owner = state.mappings().meta().get("owner");
        return owner != null && INDEX_OWNER.equals(owner.to(String.class));
    }

    private static boolean retryable(int status) {
        return status == 408 || status == 429 || status == 502 || status == 503 || status == 504;
    }

    private static boolean pauseBeforeRetry(int attempt) {
        try {
            Thread.sleep(200L * attempt);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public record BatchResult(int succeeded, int failed) {
    }

}
