package cn.qianye.basic.module.search.service.hotsong;

import cn.qianye.basic.framework.common.pojo.PageResult;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongCreateReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongPageReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongUpdateEnabledReqVO;
import cn.qianye.basic.module.search.controller.admin.hotsong.vo.HotSongUpdateReqVO;
import cn.qianye.basic.module.search.dal.dataobject.hotsong.HotSongDO;
import jakarta.validation.Valid;

public interface HotSongService {

    Long createHotSong(@Valid HotSongCreateReqVO createReqVO);

    void updateHotSong(@Valid HotSongUpdateReqVO updateReqVO);

    void updateHotSongEnabled(@Valid HotSongUpdateEnabledReqVO updateReqVO);

    void deleteHotSong(Long id);

    HotSongDO getHotSong(Long id);

    PageResult<HotSongDO> getHotSongPage(HotSongPageReqVO pageReqVO);

}
