package cn.qianye.basic.module.search.controller.admin.hotsong.vo;

import cn.qianye.basic.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 单曲搜索歌曲分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class HotSongPageReqVO extends PageParam {

    @Schema(description = "歌名")
    private String name;

    @Schema(description = "版权状态 0无版权 1有版权")
    @Min(value = 0, message = "版权状态只能为 0 或 1")
    @Max(value = 1, message = "版权状态只能为 0 或 1")
    private Integer isCopyright;

    @Schema(description = "发布状态 0无效 1有效")
    @Min(value = 0, message = "发布状态只能为 0 或 1")
    @Max(value = 1, message = "发布状态只能为 0 或 1")
    private Integer firstStartState;

    @Schema(description = "上下架状态 0下架 1上架")
    @Min(value = 0, message = "上下架状态只能为 0 或 1")
    @Max(value = 1, message = "上下架状态只能为 0 或 1")
    private Integer isEnabled;

}
