package cn.qianye.basic.module.search.dal.dataobject.hotsong;

import lombok.*;
import java.time.LocalDate;
import com.baomidou.mybatisplus.annotation.*;
import cn.qianye.basic.framework.mybatis.core.dataobject.BaseDO;

/**
 * 单曲搜索歌曲 DO
 *
 * @author 千夜
 */
@TableName("index_hot_song")
@KeySequence("index_hot_song_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotSongDO extends BaseDO {

    /**
     * 内部主键
     */
    @TableId
    private Long id;
    /**
     * 外部歌曲 ID
     */
    private String orgId;
    /**
     * 歌名
     */
    private String name;
    /**
     * 歌手名
     */
    private String singerName;
    /**
     * 专辑名
     */
    private String albumName;
    /**
     * 热度
     */
    private Long hot;
    /**
     * 版权状态 0无 1有
     */
    private Integer isCopyright;
    /**
     * 版权到期日，含当日
     */
    private LocalDate invalidate;
    /**
     * 上下架状态 0下架 1上架
     */
    private Integer isEnabled;
    /**
     * 发布状态 0无效 1有效
     */
    private Integer firstStartState;
    /**
     * 发行日期
     */
    private LocalDate releaseDate;


}
