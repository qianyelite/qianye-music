package cn.qianye.basic.module.search.service.hotsong;

import cn.qianye.basic.framework.common.pojo.PageResult;
import cn.qianye.basic.framework.common.util.object.BeanUtils;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongCreateReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongPageReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongUpdateEnabledReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongUpdateReqVO;
import cn.qianye.basic.module.search.dal.dataobject.hotsong.HotSongDO;
import cn.qianye.basic.module.search.dal.mysql.hotsong.HotSongMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import static cn.qianye.basic.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.qianye.basic.module.search.enums.ErrorCodeConstants.HOT_SONG_NOT_EXISTS;

@Service
@Validated
public class HotSongServiceImpl implements HotSongService {

    @Resource
    private HotSongMapper hotSongMapper;

    @Override
    public Long createHotSong(HotSongCreateReqVO createReqVO) {
        HotSongDO hotSong = BeanUtils.toBean(createReqVO, HotSongDO.class);
        if (hotSong.getHot() == null) {
            hotSong.setHot(0L);
        }
        hotSong.setIsEnabled(0);
        hotSong.setFirstStartState(1);
        hotSongMapper.insert(hotSong);
        return hotSong.getId();
    }

    @Override
    public void updateHotSong(HotSongUpdateReqVO updateReqVO) {
        HotSongDO hotSong = BeanUtils.toBean(updateReqVO, HotSongDO.class);
        if (hotSongMapper.updateSongFields(hotSong) == 0) {
            getHotSong(hotSong.getId());
        }
    }

    @Override
    public void updateHotSongEnabled(HotSongUpdateEnabledReqVO updateReqVO) {
        HotSongDO hotSong = HotSongDO.builder()
                .id(updateReqVO.getId())
                .isEnabled(updateReqVO.getIsEnabled())
                .build();
        // 数据库可能只返回实际变更的行数，同状态重复提交时仍允许成功。
        if (hotSongMapper.updateById(hotSong) == 0) {
            getHotSong(hotSong.getId());
        }
    }

    @Override
    public void deleteHotSong(Long id) {
        if (hotSongMapper.deleteById(id) == 0) {
            throw exception(HOT_SONG_NOT_EXISTS);
        }
    }

    @Override
    public HotSongDO getHotSong(Long id) {
        HotSongDO hotSong = hotSongMapper.selectById(id);
        if (hotSong == null) {
            throw exception(HOT_SONG_NOT_EXISTS);
        }
        return hotSong;
    }

    @Override
    public PageResult<HotSongDO> getHotSongPage(HotSongPageReqVO pageReqVO) {
        return hotSongMapper.selectPage(pageReqVO);
    }

}
