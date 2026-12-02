package cn.qianye.basic.module.search.dal.mysql.hotsong;

import cn.qianye.basic.framework.common.pojo.PageResult;
import cn.qianye.basic.framework.mybatis.core.mapper.BaseMapperX;
import cn.qianye.basic.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongPageReqVO;
import cn.qianye.basic.module.search.dal.dataobject.hotsong.HotSongDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface HotSongMapper extends BaseMapperX<HotSongDO> {

    default PageResult<HotSongDO> selectPage(HotSongPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<HotSongDO>()
                .likeIfPresent(HotSongDO::getName, reqVO.getName())
                .eqIfPresent(HotSongDO::getIsCopyright, reqVO.getIsCopyright())
                .eqIfPresent(HotSongDO::getIsEnabled, reqVO.getIsEnabled())
                .eqIfPresent(HotSongDO::getFirstStartState, reqVO.getFirstStartState())
                .orderByDesc(HotSongDO::getId));
    }

    /**
     * 更新歌曲编辑字段，可空字段提交 null 时直接清空数据库中的值。
     */
    default int updateSongFields(HotSongDO song) {
        return update(new HotSongDO(), Wrappers.<HotSongDO>lambdaUpdate()
                .eq(HotSongDO::getId, song.getId())
                .set(HotSongDO::getName, song.getName())
                .set(HotSongDO::getSingerName, song.getSingerName())
                .set(HotSongDO::getAlbumName, song.getAlbumName())
                .set(HotSongDO::getHot, song.getHot())
                .set(HotSongDO::getIsCopyright, song.getIsCopyright())
                .set(HotSongDO::getInvalidate, song.getInvalidate())
                .set(HotSongDO::getReleaseDate, song.getReleaseDate()));
    }

    Page<HotSongDO> selectSearchPage(@Param("page") Page<HotSongDO> page,
                                    @Param("pattern") String pattern,
                                    @Param("businessDate") LocalDate businessDate);

}
