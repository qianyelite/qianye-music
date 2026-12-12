package cn.qianye.basic.module.search.service.song;

import cn.qianye.basic.module.search.controller.admin.song.vo.SongResourceRespVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchReqVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchRespVO;

public interface SongSearchService {

    SongResourceRespVO getResources(Long id);

    SongSearchRespVO search(SongSearchReqVO reqVO, String traceId);

}
