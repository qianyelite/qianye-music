package cn.qianye.basic.module.search.config;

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
public class SongSearchProperties {

    @NotBlank
    @Pattern(regexp = "[a-z0-9][a-z0-9_-]{0,99}")
    private String indexName = "index_hot_song";

}
