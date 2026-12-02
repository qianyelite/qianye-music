package cn.qianye.basic.module.search.controller.admin.hotsong.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static cn.qianye.basic.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY;

@Schema(description = "管理后台 - 单曲搜索歌曲 Response VO")
@Data
public class HotSongRespVO {

    @Schema(description = "内部主键", requiredMode = Schema.RequiredMode.REQUIRED, example = "6867")
    private Long id;

    @Schema(description = "外部歌曲 ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "31027")
    private String orgId;

    @Schema(description = "歌名", requiredMode = Schema.RequiredMode.REQUIRED, example = "赵六")
    private String name;

    @Schema(description = "歌手名", requiredMode = Schema.RequiredMode.REQUIRED, example = "张三")
    private String singerName;

    @Schema(description = "专辑名", example = "李四")
    private String albumName;

    @Schema(description = "热度", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long hot;

    @Schema(description = "版权状态 0无 1有", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer isCopyright;

    @Schema(description = "版权到期日，含当日")
    @JsonFormat(pattern = FORMAT_YEAR_MONTH_DAY)
    private LocalDate invalidate;

    @Schema(description = "上下架状态 0下架 1上架", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer isEnabled;

    @Schema(description = "发布状态 0无效 1有效", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer firstStartState;

    @Schema(description = "发行日期")
    @JsonFormat(pattern = FORMAT_YEAR_MONTH_DAY)
    private LocalDate releaseDate;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
