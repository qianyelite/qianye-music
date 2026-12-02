package cn.qianye.basic.module.search.controller.admin.song.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Schema(description = "管理后台 - 单曲搜索 Response VO")
@Getter
@AllArgsConstructor
public class SongSearchRespVO {

    private final String traceId;
    private final long total;
    private final List<SongSearchItemVO> list;

}
