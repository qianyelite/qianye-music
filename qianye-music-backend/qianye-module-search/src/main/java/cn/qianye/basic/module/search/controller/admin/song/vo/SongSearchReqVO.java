package cn.qianye.basic.module.search.controller.admin.song.vo;

import cn.hutool.core.util.StrUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - 单曲搜索 Request VO")
@Data
public class SongSearchReqVO {

    @NotBlank(message = "关键词不能为空")
    @Size(max = 100, message = "关键词最多 100 个字符")
    private String keyword;

    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码最小值为 1")
    private Integer pageNo = 1;

    @NotNull(message = "每页条数不能为空")
    @Min(value = 1, message = "每页条数最小值为 1")
    @Max(value = 100, message = "每页条数最大值为 100")
    private Integer pageSize = 20;

    public void setKeyword(String keyword) {
        this.keyword = StrUtil.trim(keyword);
    }

}
