package cn.qianye.basic.module.sync.service.song;

import cn.hutool.core.util.IdUtil;
import cn.qianye.basic.framework.common.exception.ServiceException;
import cn.qianye.basic.module.sync.config.SongIndexSyncProperties;
import cn.qianye.basic.module.sync.controller.admin.song.vo.SongIndexSyncRespVO;
import cn.qianye.basic.module.sync.controller.admin.song.vo.SongIndexSyncRespVO.Status;
import cn.qianye.basic.module.sync.dal.es.song.SongIndexDocument;
import cn.qianye.basic.module.sync.dal.es.song.SongIndexSyncRepository;
import cn.qianye.basic.module.sync.dal.mysql.song.SongIndexSyncMapper;
import cn.qianye.basic.module.sync.dal.mysql.song.SongIndexSyncRow;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static cn.qianye.basic.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.qianye.basic.module.sync.enums.ErrorCodeConstants.SONG_INDEX_SYNC_FAILED;
import static cn.qianye.basic.module.sync.enums.ErrorCodeConstants.SONG_INDEX_SYNC_RUNNING;

@Slf4j
@Service
public class SongIndexSyncService {

    private final SongIndexSyncProperties properties;
    private final RedissonClient redissonClient;
    private final SongIndexSyncMapper syncMapper;
    private final SongIndexSyncRepository repository;
    private final TransactionTemplate snapshotTransaction;

    public SongIndexSyncService(SongIndexSyncProperties properties, RedissonClient redissonClient,
                                SongIndexSyncMapper syncMapper, SongIndexSyncRepository repository,
                                PlatformTransactionManager transactionManager) {
        this.properties = properties;
        this.redissonClient = redissonClient;
        this.syncMapper = syncMapper;
        this.repository = repository;
        this.snapshotTransaction = new TransactionTemplate(transactionManager);
        snapshotTransaction.setReadOnly(true);
        snapshotTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        snapshotTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public int fillMissingResourceKeys() {
        return syncMapper.fillMissingResourceKeys();
    }

    /**
     * 串行重建同一个正式索引。临时索引完整后才开始覆盖。
     */
    public SongIndexSyncRespVO sync(String syncId) {
        RLock lock = redissonClient.getLock("search:song:index-sync:" + properties.getIndexName());
        boolean acquired = false;
        try {
            acquired = lock.tryLock();
            if (!acquired) {
                throw exception(SONG_INDEX_SYNC_RUNNING);
            }
            return rebuild(syncId, lock);
        } catch (ServiceException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            log.error("歌曲索引同步失败 syncId={}", syncId, e);
            throw exception(SONG_INDEX_SYNC_FAILED);
        } finally {
            if (acquired) {
                try {
                    if (lock.isHeldByCurrentThread()) {
                        lock.unlock();
                    }
                } catch (RuntimeException e) {
                    log.error("释放歌曲索引同步锁失败 syncId={}", syncId, e);
                }
            }
        }
    }

    /**
     * 在锁内构建并核对新索引，确认数据完整后再发布。
     */
    private SongIndexSyncRespVO rebuild(String syncId, RLock lock) throws IOException {
        long start = System.nanoTime();
        repository.findReplaceableTarget();
        String index = properties.getIndexName() + "-" + System.currentTimeMillis() + "-" + IdUtil.fastSimpleUUID();
        SyncProgress progress = new SyncProgress();
        try {
            repository.createIndex(index);
            snapshotTransaction.executeWithoutResult(status -> writeSnapshot(syncId, index, progress));
            // 快照事务结束后再核对 ES 文档数，避免发布分批写入不完整的索引。
            long temporaryCount = repository.refreshAndCount(index);
            if (progress.expectedCount != progress.processedCount || progress.expectedCount != progress.successCount
                    || progress.expectedCount != temporaryCount || progress.failureCount != 0) {
                throw new IllegalStateException("歌曲索引文档数与 MySQL 快照不一致");
            }
            if (!lock.isHeldByCurrentThread()) {
                throw new IllegalStateException("同步锁已失效");
            }
        } catch (IOException | RuntimeException e) {
            log.error("歌曲临时索引构建失败 syncId={} index={} expected={} processed={} successful={} failed={}",
                    syncId, index, progress.expectedCount, progress.processedCount, progress.successCount,
                    progress.failureCount, e);
            return finishFailure(syncId, index, progress, start, lock);
        }

        return publish(syncId, index, progress, start, lock);
    }

    /**
     * 首次计数固定快照。每批全部成功后才推进游标，避免发布缺失部分歌曲的索引。
     */
    private void writeSnapshot(String syncId, String index, SyncProgress progress) {
        progress.expectedCount = syncMapper.countForIndexSync();
        long lastId = 0;
        int batchSize = properties.getSyncBatchSize();
        while (true) {
            List<SongIndexSyncRow> batch = syncMapper.selectIndexSyncBatch(lastId, batchSize);
            if (batch.isEmpty()) {
                return;
            }
            progress.processedCount += batch.size();
            var result = repository.writeBatch(syncId, index, batch.stream().map(SongIndexDocument::from).toList());
            progress.successCount += result.succeeded();
            progress.failureCount += result.failed();
            if (result.failed() != 0) {
                throw new IllegalStateException("存在写入失败的歌曲文档");
            }
            lastId = batch.get(batch.size() - 1).getId();
        }
    }

    /**
     * 覆盖正式索引后独立核对文档数。发布失败或结果不明时保留已校验的临时索引。
     */
    private SongIndexSyncRespVO publish(String syncId, String temporaryIndex, SyncProgress progress,
                                       long start, RLock lock) {
        String index = properties.getIndexName();
        try {
            repository.replaceTarget(temporaryIndex, progress.expectedCount);
            progress.indexCount = repository.refreshAndCount(index);
            if (progress.indexCount != progress.expectedCount) {
                throw new IllegalStateException("正式索引文档数与 MySQL 快照不一致");
            }
        } catch (ServiceException e) {
            log.warn("歌曲正式索引名称冲突 syncId={} index={} temporaryIndex={}", syncId, index, temporaryIndex, e);
            throw e;
        } catch (IllegalStateException e) {
            log.error("歌曲正式索引校验失败 syncId={} index={} temporaryIndex={}", syncId, index, temporaryIndex, e);
            return progress.response(syncId, index, Status.FAILED_CLEANUP_PENDING, start, List.of(temporaryIndex));
        } catch (IOException | RuntimeException e) {
            log.error("歌曲正式索引发布未确认 syncId={} index={} temporaryIndex={}", syncId, index, temporaryIndex, e);
            return progress.response(syncId, index, Status.PUBLISH_UNCONFIRMED, start, List.of(temporaryIndex));
        }

        return finishPublished(syncId, temporaryIndex, progress, start, lock);
    }

    private SongIndexSyncRespVO finishFailure(String syncId, String temporaryIndex, SyncProgress progress,
                                             long start, RLock lock) {
        if (!cleanIndex(syncId, temporaryIndex, lock)) {
            return progress.response(syncId, properties.getIndexName(), Status.FAILED_CLEANUP_PENDING,
                    start, List.of(temporaryIndex));
        }
        throw exception(SONG_INDEX_SYNC_FAILED);
    }

    /**
     * 正式索引校验成功后，回收本轮和历史临时索引。
     */
    private SongIndexSyncRespVO finishPublished(String syncId, String temporaryIndex, SyncProgress progress,
                                               long start, RLock lock) {
        List<String> pending = new ArrayList<>();
        if (!cleanIndex(syncId, temporaryIndex, lock)) {
            pending.add(temporaryIndex);
        }
        Status status = Status.PUBLISHED_CLEANUP_PENDING;
        try {
            for (String previous : repository.findManagedTemporaryIndices()) {
                if (!temporaryIndex.equals(previous) && !cleanIndex(syncId, previous, lock)) {
                    pending.add(previous);
                }
            }
            if (pending.isEmpty()) {
                status = Status.COMPLETED;
            }
        } catch (IOException | RuntimeException e) {
            log.error("无法枚举待清理的歌曲索引 syncId={} index={}", syncId, properties.getIndexName(), e);
        }
        SongIndexSyncRespVO response = progress.response(syncId, properties.getIndexName(), status, start, pending);
        log.info("歌曲索引同步结束 result={}", response);
        return response;
    }

    private boolean cleanIndex(String syncId, String index, RLock lock) {
        try {
            if (!lock.isHeldByCurrentThread()) {
                throw new IllegalStateException("同步锁已失效");
            }
            repository.deleteInactiveIndex(index);
            return true;
        } catch (IOException | RuntimeException e) {
            log.warn("歌曲索引清理待重试 syncId={} index={}", syncId, index, e);
            return false;
        }
    }

    private static class SyncProgress {

        private long expectedCount;
        private long processedCount;
        private long successCount;
        private long failureCount;
        private long indexCount;

        private SongIndexSyncRespVO response(String syncId, String index, Status status, long start,
                                            List<String> pendingCleanupIndices) {
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            return new SongIndexSyncRespVO(syncId, index, status, expectedCount, processedCount, successCount,
                    failureCount, indexCount, elapsedMs, pendingCleanupIndices);
        }
    }

}
