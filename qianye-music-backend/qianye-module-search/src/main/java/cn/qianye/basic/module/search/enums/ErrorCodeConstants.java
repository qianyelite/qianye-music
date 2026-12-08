package cn.qianye.basic.module.search.enums;

import cn.qianye.basic.framework.common.exception.ErrorCode;

/**
 * 搜索模块错误码，使用 1-003-000-000 段。
 */
public interface ErrorCodeConstants {

    ErrorCode HOT_SONG_NOT_EXISTS = new ErrorCode(1_003_000_000, "单曲搜索歌曲不存在");
    ErrorCode SONG_INDEX_NOT_READY = new ErrorCode(1_003_000_001, "搜索索引未就绪");
    ErrorCode SONG_SEARCH_UNAVAILABLE = new ErrorCode(1_003_000_002, "搜索暂不可用");

}
