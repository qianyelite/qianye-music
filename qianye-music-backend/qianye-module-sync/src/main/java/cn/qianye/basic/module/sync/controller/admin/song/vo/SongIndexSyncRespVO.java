package cn.qianye.basic.module.sync.controller.admin.song.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "管理后台 - 歌曲索引全量同步结果")
public record SongIndexSyncRespVO(String syncId, String indexName, Status status, long expectedCount,
                                 long processedCount, long successCount, long failureCount, long indexCount,
                                 long elapsedMs, List<String> pendingCleanupIndices) {

    public enum Status {
        COMPLETED,
        PUBLISHED_CLEANUP_PENDING,
        FAILED_CLEANUP_PENDING,
        PUBLISH_UNCONFIRMED
    }

}
