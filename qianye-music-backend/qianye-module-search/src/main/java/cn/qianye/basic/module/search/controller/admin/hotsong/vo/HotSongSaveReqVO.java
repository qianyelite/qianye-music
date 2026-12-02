package cn.qianye.basic.module.search.controller.admin.hotsong.vo;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

import static cn.qianye.basic.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY;

@Data
public abstract class HotSongSaveReqVO {

    @NotBlank(message = "歌名不能为空")
    @Size(max = 255, message = "歌名最多 255 个字符")
    private String name;

    @NotBlank(message = "歌手名不能为空")
    @Size(max = 255, message = "歌手名最多 255 个字符")
    private String singerName;

    @Size(max = 255, message = "专辑名最多 255 个字符")
    private String albumName;

    @PositiveOrZero(message = "热度不能为负数")
    private Long hot;

    @NotNull(message = "版权状态不能为空")
    @Min(value = 0, message = "版权状态只能为 0 或 1")
    @Max(value = 1, message = "版权状态只能为 0 或 1")
    private Integer isCopyright;

    @JsonFormat(pattern = FORMAT_YEAR_MONTH_DAY)
    private LocalDate invalidate;

    @JsonFormat(pattern = FORMAT_YEAR_MONTH_DAY)
    private LocalDate releaseDate;

    public void setName(String name) {
        this.name = StrUtil.trim(name);
    }

    public void setSingerName(String singerName) {
        this.singerName = StrUtil.trim(singerName);
    }

}
