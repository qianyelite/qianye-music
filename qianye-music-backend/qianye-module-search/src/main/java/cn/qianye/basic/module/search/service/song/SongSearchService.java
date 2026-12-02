package cn.qianye.basic.module.search.service.song;

import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchReqVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchRespVO;

public interface SongSearchService {

    SongSearchRespVO search(SongSearchReqVO reqVO, String traceId);

}
