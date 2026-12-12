package cn.qianye.basic.module.search.dal.es.song;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SongIndexDocument(Long id, String orgId, String name, String singerName, String albumName,
                                Long hot, Integer isCopyright, Integer isEnabled, Integer firstStartState,
                                String invalidate, String releaseDate,
                                String audioKey, String coverKey, String lyricsKey) {
}
