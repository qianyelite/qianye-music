package cn.qianye.basic.module.search.dal.es.song;

import cn.qianye.basic.module.search.config.SongSearchProperties;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.time.LocalDate;

@Repository
@RequiredArgsConstructor
public class SongIndexRepository {

    public static final int MAX_RESULT_WINDOW = 10_000;

    private final ElasticsearchClient client;
    private final SongSearchProperties properties;

    /**
     * 通过固定索引名搜索。歌名命中取 2 分，歌手或专辑取 1 分，多字段命中取最高档。
     */
    public SearchResponse<SongIndexDocument> search(String keyword, LocalDate businessDate, int from, int size)
            throws IOException {
        String inclusiveDate = businessDate + "T00:00:00Z";
        Query expiration = Query.of(query -> query.bool(bool -> bool
                .should(missing -> missing.bool(b -> b.mustNot(q -> q.exists(e -> e.field("invalidate")))))
                .should(range -> range.range(r -> r.date(d -> d.field("invalidate")
                        .gte(inclusiveDate).format("strict_date_optional_time"))))
                .minimumShouldMatch("1")));
        return client.search(request -> request.index(properties.getIndexName()).from(from).size(size)
                        .allowPartialSearchResults(false)
                        .trackTotalHits(total -> total.enabled(true))
                        .query(q -> q.bool(bool -> bool
                                .filter(t -> t.term(term -> term.field("isEnabled").value(1L)))
                                .filter(t -> t.term(term -> term.field("firstStartState").value(1L)))
                                .filter(t -> t.term(term -> term.field("isCopyright").value(1L)))
                                .filter(expiration)
                                .must(m -> m.disMax(disMax -> disMax.tieBreaker(0.0)
                                        .queries(match("name", keyword, 2.0F), match("singerName", keyword, 1.0F),
                                                match("albumName", keyword, 1.0F))))))
                        .sort(sort -> sort.score(score -> score.order(SortOrder.Desc)))
                        .sort(sort -> sort.field(field -> field.field("hot").order(SortOrder.Desc)))
                        .sort(sort -> sort.field(field -> field.field("id").order(SortOrder.Desc))),
                SongIndexDocument.class);
    }

    private static Query match(String field, String keyword, float boost) {
        return Query.of(query -> query.constantScore(score -> score.boost(boost)
                .filter(filter -> filter.match(match -> match.field(field).query(keyword).operator(Operator.And)))));
    }

}
