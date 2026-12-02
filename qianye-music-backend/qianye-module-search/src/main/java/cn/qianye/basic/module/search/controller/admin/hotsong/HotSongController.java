package cn.qianye.basic.module.search.controller.admin.hotsong;

import cn.qianye.basic.framework.common.pojo.CommonResult;
import cn.qianye.basic.framework.common.pojo.PageResult;
import cn.qianye.basic.framework.common.util.object.BeanUtils;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongCreateReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongPageReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongRespVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongUpdateEnabledReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongUpdateReqVO;
import cn.qianye.basic.module.search.dal.dataobject.hotsong.HotSongDO;
import cn.qianye.basic.module.search.service.hotsong.HotSongService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.qianye.basic.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 单曲搜索歌曲")
@RestController
@RequestMapping("/search/hot-song")
@Validated
public class HotSongController {

    @Resource
    private HotSongService hotSongService;

    @PostMapping("/create")
    @Operation(summary = "创建单曲搜索歌曲")
    @PreAuthorize("@ss.hasPermission('search:hot-song:create')")
    public CommonResult<Long> createHotSong(@Valid @RequestBody HotSongCreateReqVO createReqVO) {
        return success(hotSongService.createHotSong(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新单曲搜索歌曲")
    @PreAuthorize("@ss.hasPermission('search:hot-song:update')")
    public CommonResult<Boolean> updateHotSong(@Valid @RequestBody HotSongUpdateReqVO updateReqVO) {
        hotSongService.updateHotSong(updateReqVO);
        return success(true);
    }

    @PutMapping("/update-enabled")
    @Operation(summary = "更新单曲搜索歌曲上下架状态")
    @PreAuthorize("@ss.hasPermission('search:hot-song:update')")
    public CommonResult<Boolean> updateHotSongEnabled(@Valid @RequestBody HotSongUpdateEnabledReqVO updateReqVO) {
        hotSongService.updateHotSongEnabled(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除单曲搜索歌曲")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('search:hot-song:delete')")
    public CommonResult<Boolean> deleteHotSong(@RequestParam("id") Long id) {
        hotSongService.deleteHotSong(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得单曲搜索歌曲")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('search:hot-song:query')")
    public CommonResult<HotSongRespVO> getHotSong(@RequestParam("id") Long id) {
        HotSongDO hotSong = hotSongService.getHotSong(id);
        return success(BeanUtils.toBean(hotSong, HotSongRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得单曲搜索歌曲分页")
    @PreAuthorize("@ss.hasPermission('search:hot-song:query')")
    public CommonResult<PageResult<HotSongRespVO>> getHotSongPage(@Valid HotSongPageReqVO pageReqVO) {
        PageResult<HotSongDO> pageResult = hotSongService.getHotSongPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, HotSongRespVO.class));
    }

}
