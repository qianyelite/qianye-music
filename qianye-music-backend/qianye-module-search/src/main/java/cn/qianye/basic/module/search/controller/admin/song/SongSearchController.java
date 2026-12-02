package cn.qianye.basic.module.search.controller.admin.song;

import cn.hutool.core.util.IdUtil;
import cn.qianye.basic.framework.common.pojo.CommonResult;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchReqVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchRespVO;
import cn.qianye.basic.module.search.service.song.SongSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.qianye.basic.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 单曲搜索")
@RestController
@RequestMapping("/search/song")
public class SongSearchController {

    @Resource
    private SongSearchService songSearchService;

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
