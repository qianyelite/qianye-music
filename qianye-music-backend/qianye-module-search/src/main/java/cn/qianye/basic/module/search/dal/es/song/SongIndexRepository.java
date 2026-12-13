package cn.qianye.basic.module.search.dal.es.song;

import cn.qianye.basic.module.search.config.SongSearchProperties;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class SongIndexRepository {

    public static final int MAX_RESULT_WINDOW = 10_000;

    private final ElasticsearchClient client;
    private final SongSearchProperties properties;

    /** 快捷标签只统计最热的 100 首可用歌曲。 */
    public List<SongIndexDocument> findAvailableForTags(LocalDate businessDate) throws IOException {
        var result = client.search(request -> request.index(properties.getIndexName()).size(100)
                        .allowPartialSearchResults(false)
                        .source(source -> source.filter(filter -> filter.includes("name", "singerName")))
                        .query(q -> q.bool(bool -> available(bool, businessDate)))
                        .sort(sort -> sort.field(field -> field.field("hot").order(SortOrder.Desc)))
                        .sort(sort -> sort.field(field -> field.field("id").order(SortOrder.Desc))),
                SongIndexDocument.class);
        checkComplete(result, false);
        return result.hits().hits().stream().map(hit -> hit.source()).toList();
    }

    public SongIndexDocument findFirstAvailable(LocalDate businessDate) throws IOException {
        var result = client.search(request -> request.index(properties.getIndexName()).size(1)
                        .allowPartialSearchResults(false)
                        .query(q -> q.bool(bool -> available(bool, businessDate)))
                        .sort(sort -> sort.field(field -> field.field("id").order(SortOrder.Asc))),
                SongIndexDocument.class);
        checkComplete(result, false);
        var hits = result.hits().hits();
        return hits.isEmpty() ? null : hits.get(0).source();
    }

    /**
     * 按内部歌曲 ID 查询，未命中或不符合搜索条件时返回 null。
     */
    public SongIndexDocument findAvailableById(Long id, LocalDate businessDate) throws IOException {
        var result = client.search(request -> request.index(properties.getIndexName()).size(1)
                        .allowPartialSearchResults(false)
                        .query(q -> q.bool(bool -> available(bool, businessDate)
                                .filter(t -> t.term(term -> term.field("id").value(id.longValue()))))),
                SongIndexDocument.class);
        checkComplete(result, false);
        var hits = result.hits().hits();
        return hits.isEmpty() ? null : hits.get(0).source();
    }

    /**
     * 通过固定索引名搜索。歌名命中取 2 分，歌手或专辑取 1 分，多字段命中取最高档。
     */
    public SearchResponse<SongIndexDocument> search(String keyword, LocalDate businessDate, int from, int size)
            throws IOException {
        var result = client.search(request -> request.index(properties.getIndexName()).from(from).size(size)
                        .allowPartialSearchResults(false)
                        .trackTotalHits(total -> total.enabled(true))
                        .query(q -> q.bool(bool -> available(bool, businessDate)
                                .must(m -> m.disMax(disMax -> disMax.tieBreaker(0.0)
                                        .queries(match("name", keyword, 2.0F), match("singerName", keyword, 1.0F),
                                                match("albumName", keyword, 1.0F))))))
                        .sort(sort -> sort.score(score -> score.order(SortOrder.Desc)))
                        .sort(sort -> sort.field(field -> field.field("hot").order(SortOrder.Desc)))
                        .sort(sort -> sort.field(field -> field.field("id").order(SortOrder.Desc))),
                SongIndexDocument.class);
        if (result != null) {
            checkComplete(result, true);
        }
        return result;
    }

    private static void checkComplete(SearchResponse<SongIndexDocument> result, boolean requireTotal) throws IOException {
        // 分页依赖准确的命中总数，按 ID 获取资源只需要确认查询完整。
        if (result.timedOut() || result.shards().failed().longValue() != 0
                || (requireTotal && result.hits().total() == null)) {
            throw new IOException("ES 查询未取得完整结果");
        }
    }

    /**
     * 搜索和资源签名共用上架、首发、版权及有效期限制，避免通过 ID 访问已下架歌曲。
     */
    private static BoolQuery.Builder available(BoolQuery.Builder bool, LocalDate businessDate) {
        // 失效日当天仍可用，未设置失效日的歌曲长期有效。
        String inclusiveDate = businessDate + "T00:00:00Z";
        Query expiration = Query.of(query -> query.bool(b -> b
                .should(missing -> missing.bool(m -> m.mustNot(q -> q.exists(e -> e.field("invalidate")))))
                .should(range -> range.range(r -> r.date(d -> d.field("invalidate")
                        .gte(inclusiveDate).format("strict_date_optional_time"))))
                .minimumShouldMatch("1")));
        return bool.filter(t -> t.term(term -> term.field("isEnabled").value(1L)))
                .filter(t -> t.term(term -> term.field("firstStartState").value(1L)))
                .filter(t -> t.term(term -> term.field("isCopyright").value(1L)))
                .filter(expiration);
    }

    private static Query match(String field, String keyword, float boost) {
        return Query.of(query -> query.constantScore(score -> score.boost(boost)
                .filter(filter -> filter.match(match -> match.field(field).query(keyword).operator(Operator.And)))));
    }

}
