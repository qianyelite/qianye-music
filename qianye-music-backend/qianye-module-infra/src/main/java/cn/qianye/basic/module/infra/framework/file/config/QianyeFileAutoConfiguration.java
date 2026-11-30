package cn.qianye.basic.module.infra.framework.file.config;

import cn.qianye.basic.module.infra.framework.file.core.client.FileClientFactory;
import cn.qianye.basic.module.infra.framework.file.core.client.FileClientFactoryImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件配置类
 *
 */
@Configuration(proxyBeanMethods = false)
public class QianyeFileAutoConfiguration {

    @Bean
    public FileClientFactory fileClientFactory() {
        return new FileClientFactoryImpl();
    }

}
