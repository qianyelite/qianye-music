package cn.qianye.basic.module.sync.controller.admin.song;

import cn.hutool.core.util.IdUtil;
import cn.qianye.basic.framework.common.pojo.CommonResult;
import cn.qianye.basic.module.sync.controller.admin.song.vo.SongIndexSyncRespVO;
import cn.qianye.basic.module.sync.service.song.SongIndexSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.qianye.basic.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 歌曲索引同步")
@RestController
@RequestMapping("/search/song")
@RequiredArgsConstructor
public class SongIndexSyncController {

    private final SongIndexSyncService syncService;

    @PostMapping("/init-resource")
    @Operation(summary = "批量补齐歌曲资源路径，返回更新的歌曲数")
    @PreAuthorize("@ss.hasPermission('search:hot-song:create')")
    public CommonResult<Integer> initResource() {
        return success(syncService.fillMissingResourceKeys());
    }

    @PostMapping("/sync")
    @Operation(summary = "手动全量同步歌曲索引")
    @PreAuthorize("@ss.hasPermission('search:hot-song:create')")
    public CommonResult<SongIndexSyncRespVO> sync(HttpServletResponse response) {
        String syncId = IdUtil.fastSimpleUUID();
        response.setHeader("X-Trace-Id", syncId);
        return success(syncService.sync(syncId));
    }

}
