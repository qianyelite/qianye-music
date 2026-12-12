package cn.qianye.basic.module.search.controller.admin.song.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "管理后台 - 单曲资源临时访问地址")
public record SongResourceRespVO(String audioUrl, String coverUrl, String lyricsUrl) {
}
