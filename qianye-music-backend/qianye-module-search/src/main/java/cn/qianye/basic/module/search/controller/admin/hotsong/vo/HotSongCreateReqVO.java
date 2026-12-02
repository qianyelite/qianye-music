package cn.qianye.basic.module.search.controller.admin.hotsong.vo;

import cn.hutool.core.util.StrUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 单曲搜索歌曲新增 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class HotSongCreateReqVO extends HotSongSaveReqVO {

    @NotBlank(message = "外部歌曲 ID 不能为空")
    @Size(max = 40, message = "外部歌曲 ID 最多 40 个字符")
    private String orgId;

    public void setOrgId(String orgId) {
        this.orgId = StrUtil.trim(orgId);
    }

}
