package cn.qianye.basic.module.search.controller.admin.hotsong.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 单曲搜索歌曲编辑 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class HotSongUpdateReqVO extends HotSongSaveReqVO {

    @NotNull(message = "歌曲 ID 不能为空")
    @Positive(message = "歌曲 ID 必须大于 0")
    private Long id;

    @Override
    @NotNull(message = "热度不能为空")
    public Long getHot() {
        return super.getHot();
    }

}
