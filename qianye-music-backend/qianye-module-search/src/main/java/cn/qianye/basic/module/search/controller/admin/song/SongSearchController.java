package cn.qianye.basic.module.search.controller.admin.song;

import cn.hutool.core.util.IdUtil;
import cn.qianye.basic.framework.common.exception.ServiceException;
import cn.qianye.basic.framework.common.pojo.CommonResult;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongResourceRespVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchItemVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchReqVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchRespVO;
import cn.qianye.basic.module.search.dal.es.song.SongIndexRepository;
import cn.qianye.basic.module.search.service.song.SongSearchService;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.qianye.basic.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.qianye.basic.framework.common.pojo.CommonResult.success;
import static cn.qianye.basic.module.search.enums.ErrorCodeConstants.SONG_INDEX_NOT_READY;
import static cn.qianye.basic.module.search.enums.ErrorCodeConstants.SONG_SEARCH_UNAVAILABLE;

@Slf4j
@Tag(name = "管理后台 - 单曲搜索")
@RestController
@RequestMapping("/search/song")
public class SongSearchController {

    @Resource
    private SongSearchService songSearchService;

    @Resource
    private SongIndexRepository songIndexRepository;

    @GetMapping("/tags")
    @Operation(summary = "获取热门歌名和热门歌曲中常见的歌手标签")
    @PreAuthorize("@ss.hasPermission('search:song:query')")
    public CommonResult<List<String>> tags(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        try {
            var songs = songIndexRepository.findAvailableForTags(LocalDate.now(ZoneId.of("Asia/Shanghai")));
            if (songs.isEmpty()) {
                return success(List.of());
            }
            List<String> tags = new ArrayList<>();
            tags.add(songs.get(0).name());
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (var song : songs) {
                for (String singer : song.singerName().split("/")) {
                    if (!singer.isBlank()) {
                        counts.merge(singer.strip(), 1, Integer::sum);
                    }
                }
            }
            counts.remove(tags.get(0));
            counts.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .limit(5)
                    .forEach(entry -> tags.add(entry.getKey()));
            return success(tags);
        } catch (IOException | RuntimeException e) {
            log.error("快捷搜索标签查询失败", e);
            throw searchException(e);
        }
    }

    @GetMapping("/first")
    @Operation(summary = "按内部 ID 获取第一首可用歌曲")
    @PreAuthorize("@ss.hasPermission('search:song:query')")
    public CommonResult<SongSearchItemVO> first(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        try {
            var song = songIndexRepository.findFirstAvailable(LocalDate.now(ZoneId.of("Asia/Shanghai")));
            if (song == null) {
                return success(null);
            }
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
            return success(item);
        } catch (IOException | RuntimeException e) {
            log.error("默认歌曲查询失败", e);
            throw searchException(e);
        }
    }

    private static ServiceException searchException(Exception e) {
        if (e instanceof ElasticsearchException es && es.status() == 404
                && "index_not_found_exception".equals(es.error().type())) {
            return exception(SONG_INDEX_NOT_READY);
        }
        return exception(SONG_SEARCH_UNAVAILABLE);
    }

    @GetMapping("/{id}/resources")
    @Operation(summary = "获取单曲资源临时访问地址")
    @PreAuthorize("@ss.hasPermission('search:song:query')")
    public CommonResult<SongResourceRespVO> getResources(@PathVariable("id") Long id, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return success(songSearchService.getResources(id));
    }

    @PostMapping
    @Operation(summary = "搜索单曲")
    @PreAuthorize("@ss.hasPermission('search:song:query')")
    public CommonResult<SongSearchRespVO> search(@Valid @RequestBody SongSearchReqVO reqVO,
                                                 HttpServletResponse response) {
        String traceId = IdUtil.fastSimpleUUID();
        response.setHeader("X-Trace-Id", traceId);
        return success(songSearchService.search(reqVO, traceId));
    }

}
