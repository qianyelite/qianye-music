package cn.qianye.basic.module.search.controller.admin.song.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

import static cn.qianye.basic.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY;

@Schema(description = "管理后台 - 单曲搜索结果")
@Data
public class SongSearchItemVO {

    private Long id;
    private String orgId;
    private String name;
    private String singerName;
    private String albumName;
    private String audioKey;
    private String coverKey;
    private String lyricsKey;
    private Long hot;

    @JsonFormat(pattern = FORMAT_YEAR_MONTH_DAY)
    private LocalDate releaseDate;

}
