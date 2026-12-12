package cn.qianye.basic.module.sync.dal.mysql.song;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SongIndexSyncMapper {

    int fillMissingResourceKeys();

    long countForIndexSync();

    List<SongIndexSyncRow> selectIndexSyncBatch(@Param("lastId") long lastId, @Param("batchSize") int batchSize);

}
