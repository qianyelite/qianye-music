package cn.qianye.basic.module.search.service.song;

import cn.qianye.basic.framework.common.util.object.BeanUtils;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchItemVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchReqVO;
import cn.qianye.basic.module.search.controller.admin.song.vo.SongSearchRespVO;
import cn.qianye.basic.module.search.dal.dataobject.hotsong.HotSongDO;
import cn.qianye.basic.module.search.dal.mysql.hotsong.HotSongMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SongSearchServiceImpl implements SongSearchService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int LOG_KEYWORD_MAX_LENGTH = 50;

    @Resource
    private HotSongMapper hotSongMapper;

    /**
     * 按上海业务日查询可搜索歌曲，同一次查询共用一个到期判断日期和日志编号。
     * 分页超出末页时保留总量，返回空列表。
     */
    @Override
    public SongSearchRespVO search(SongSearchReqVO reqVO, String traceId) {
        long startNanos = System.nanoTime();
        String keyword = reqVO.getKeyword();
        String logKeyword = keyword.substring(0, Math.min(keyword.length(), LOG_KEYWORD_MAX_LENGTH))
                .replace('\r', ' ').replace('\n', ' ');
        try {
            Page<HotSongDO> page = new Page<>(reqVO.getPageNo(), reqVO.getPageSize());
            // 排序依赖关键词参数，COUNT 使用原查询作为子查询，保留全部参数绑定。
            page.setOptimizeCountSql(false);
            Page<HotSongDO> result = hotSongMapper.selectSearchPage(page, toLikePattern(keyword),
                    LocalDate.now(BUSINESS_ZONE));
            List<SongSearchItemVO> items = BeanUtils.toBean(result.getRecords(), SongSearchItemVO.class);
            log.info("单曲搜索成功 traceId={} keyword={} pageNo={} pageSize={} total={} returned={} elapsedMs={}",
                    traceId, logKeyword, reqVO.getPageNo(), reqVO.getPageSize(), result.getTotal(), items.size(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            return new SongSearchRespVO(traceId, result.getTotal(), items);
        } catch (RuntimeException e) {
            log.error("单曲搜索失败 traceId={} pageNo={} pageSize={} elapsedMs={}",
                    traceId, reqVO.getPageNo(), reqVO.getPageSize(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos), e);
            throw e;
        }
    }

    private String toLikePattern(String keyword) {
        // 先转义原有的 !，再为 % 和 _ 添加转义前缀。
        return "%" + keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

}
