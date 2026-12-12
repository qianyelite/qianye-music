package cn.qianye.basic.module.sync.dal.es.song;

import cn.qianye.basic.module.sync.dal.mysql.song.SongIndexSyncRow;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SongIndexDocument(Long id, String orgId, String name, String singerName, String albumName,
                                Long hot, Integer isCopyright, Integer isEnabled, Integer firstStartState,
                                String invalidate, String releaseDate,
                                String audioKey, String coverKey, String lyricsKey) {

    public static SongIndexDocument from(SongIndexSyncRow song) {
        return new SongIndexDocument(song.getId(), song.getOrgId(), song.getName(), song.getSingerName(),
                song.getAlbumName(), song.getHot(), song.getIsCopyright(), song.getIsEnabled(),
                song.getFirstStartState(), format(song.getInvalidate()), format(song.getReleaseDate()),
                song.getAudioKey(), song.getCoverKey(), song.getLyricsKey());
    }

    private static String format(LocalDate date) {
        return date == null ? null : date.toString();
    }
}
