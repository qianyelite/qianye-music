package cn.qianye.basic.module.sync.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties(prefix = "qianye.search.song")
@Validated
@Data
public class SongIndexSyncProperties {

    @NotBlank
    @Pattern(regexp = "[a-z0-9][a-z0-9_-]{0,99}")
    private String indexName = "index_hot_song";

    @Min(1)
    @Max(5000)
    private int syncBatchSize = 500;

}
