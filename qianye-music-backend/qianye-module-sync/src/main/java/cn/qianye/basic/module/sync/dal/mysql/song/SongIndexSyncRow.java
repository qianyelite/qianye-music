package cn.qianye.basic.module.sync.dal.mysql.song;

import lombok.Data;

import java.time.LocalDate;

/**
 * 歌曲同步快照中用于构建索引的字段。
 */
@Data
public class SongIndexSyncRow {

    private Long id;
    private String orgId;
    private String name;
    private String singerName;
    private String albumName;
    private String audioKey;
    private String coverKey;
    private String lyricsKey;
    private Long hot;
    private Integer isCopyright;
    private Integer isEnabled;
    private Integer firstStartState;
    private LocalDate invalidate;
    private LocalDate releaseDate;

}
