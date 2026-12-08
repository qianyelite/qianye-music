package cn.qianye.basic.module.sync.enums;

import cn.qianye.basic.framework.common.exception.ErrorCode;

/**
 * 歌曲索引同步错误码，沿用已对外返回的码值。
 */
public interface ErrorCodeConstants {

    ErrorCode SONG_INDEX_SYNC_RUNNING = new ErrorCode(1_003_000_003, "同步进行中");
    ErrorCode SONG_INDEX_SYNC_FAILED = new ErrorCode(1_003_000_004, "歌曲索引同步失败，请按追踪编号查看日志");
    ErrorCode SONG_INDEX_NAME_CONFLICT = new ErrorCode(1_003_000_005, "歌曲搜索别名或索引名称冲突，请检查 ES 配置");

}
