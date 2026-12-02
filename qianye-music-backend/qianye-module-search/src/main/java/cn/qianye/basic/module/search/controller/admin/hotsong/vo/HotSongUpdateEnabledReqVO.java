package cn.qianye.basic.module.search.controller.admin.hotsong.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Schema(description = "管理后台 - 单曲搜索歌曲上下架 Request VO")
@Data
public class HotSongUpdateEnabledReqVO {

    @NotNull(message = "歌曲 ID 不能为空")
    @Positive(message = "歌曲 ID 必须大于 0")
    private Long id;

    @NotNull(message = "上下架状态不能为空")
    @Min(value = 0, message = "上下架状态只能为 0 或 1")
    @Max(value = 1, message = "上下架状态只能为 0 或 1")
    private Integer isEnabled;

}
