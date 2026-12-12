package cn.qianye.basic.module.search.service.song;

import cn.qianye.basic.framework.common.exception.ServiceException;
import cn.qianye.basic.module.infra.api.file.FileApi;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongResourceRespVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchItemVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchReqVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchRespVO;
import cn.qianye.basic.module.search.dal.es.song.SongIndexDocument;
import cn.qianye.basic.module.search.dal.es.song.SongIndexRepository;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch.core.search.Hit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static cn.qianye.basic.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.qianye.basic.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;
import static cn.qianye.basic.module.search.enums.ErrorCodeConstants.HOT_SONG_NOT_EXISTS;
import static cn.qianye.basic.module.search.enums.ErrorCodeConstants.SONG_INDEX_NOT_READY;
import static cn.qianye.basic.module.search.enums.ErrorCodeConstants.SONG_SEARCH_UNAVAILABLE;

@Slf4j
@Service
@RequiredArgsConstructor
public class SongSearchServiceImpl implements SongSearchService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int LOG_KEYWORD_MAX_LENGTH = 50;

    private final SongIndexRepository repository;
    private final FileApi fileApi;

    /**
     * 仅为当前可搜索的歌曲生成临时访问地址。缺少路径的资源返回空值，不影响其他资源签名。
     */
    @Override
    public SongResourceRespVO getResources(Long id) {
        SongIndexDocument song;
        try {
            song = repository.findAvailableById(id, LocalDate.now(BUSINESS_ZONE));
        } catch (IOException | RuntimeException e) {
            log.error("单曲资源查询失败 id={}", id, e);
            throw searchException(e);
        }
        if (song == null) {
            throw exception(HOT_SONG_NOT_EXISTS);
        }
        return new SongResourceRespVO(sign(song.audioKey()), sign(song.coverKey()), sign(song.lyricsKey()));
    }

    private String sign(String key) {
        return key == null || key.isBlank() ? null : fileApi.presignGetUrl(key, null);
    }

    /**
     * 按上海业务日查询可搜索歌曲，同一次查询共用一个到期判断日期和日志编号。
     * 分页超出末页时保留总量，返回空列表。
     */
    @Override
    public SongSearchRespVO search(SongSearchReqVO reqVO, String traceId) {
        long startNanos = System.nanoTime();
        int size = reqVO.getPageSize();
        long from = (reqVO.getPageNo() - 1L) * size;
        if (from + size > SongIndexRepository.MAX_RESULT_WINDOW) {
            throw invalidParamException("单曲搜索分页最多支持前 {} 条结果", SongIndexRepository.MAX_RESULT_WINDOW);
        }
        String keyword = reqVO.getKeyword();
        String logKeyword = keyword.substring(0, Math.min(keyword.length(), LOG_KEYWORD_MAX_LENGTH))
                .replace('\r', ' ').replace('\n', ' ');

        try {
            var result = repository.search(keyword, LocalDate.now(BUSINESS_ZONE), (int) from, size);
            if (result != null) {
                List<SongSearchItemVO> items = result.hits().hits().stream()
                        .map(Hit::source)
                        .map(Objects::requireNonNull)
                        .map(SongSearchServiceImpl::toItem)
                        .toList();
                long total = result.hits().total().value();
                log.info("单曲搜索成功 traceId={} engine=es keyword={} pageNo={} pageSize={} total={} returned={} esMs={} elapsedMs={}",
                        traceId, logKeyword, reqVO.getPageNo(), size, total, items.size(), result.took(), elapsed(startNanos));
                return new SongSearchRespVO(traceId, total, items);
            }
        } catch (IOException | RuntimeException e) {
            log.error("单曲搜索失败 traceId={} engine=es pageNo={} pageSize={} elapsedMs={}",
                    traceId, reqVO.getPageNo(), size, elapsed(startNanos), e);
            throw searchException(e);
        }
        log.warn("单曲搜索索引未就绪 traceId={} engine=es elapsedMs={}", traceId, elapsed(startNanos));
        throw exception(SONG_INDEX_NOT_READY);
    }

    private static SongSearchItemVO toItem(SongIndexDocument song) {
        SongSearchItemVO item = new SongSearchItemVO();
        item.setId(song.id());
        item.setOrgId(song.orgId());
        item.setName(song.name());
        item.setSingerName(song.singerName());
        item.setAlbumName(song.albumName());
        item.setHot(song.hot());
        if (song.releaseDate() != null) {
            item.setReleaseDate(LocalDate.parse(song.releaseDate()));
        }
        return item;
    }

    private static ServiceException searchException(Exception cause) {
        // 全量同步替换正式索引时可能短暂缺失索引，其他 404 仍按查询失败处理。
        if (cause instanceof ElasticsearchException e && e.status() == 404
                && "index_not_found_exception".equals(e.error().type())) {
            return exception(SONG_INDEX_NOT_READY);
        }
        return exception(SONG_SEARCH_UNAVAILABLE);
    }

    private static long elapsed(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }

}
