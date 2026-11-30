package cn.qianye.basic.framework.idempotent.config;

import cn.qianye.basic.framework.idempotent.core.aop.IdempotentAspect;
import cn.qianye.basic.framework.idempotent.core.keyresolver.impl.DefaultIdempotentKeyResolver;
import cn.qianye.basic.framework.idempotent.core.keyresolver.impl.ExpressionIdempotentKeyResolver;
import cn.qianye.basic.framework.idempotent.core.keyresolver.IdempotentKeyResolver;
import cn.qianye.basic.framework.idempotent.core.keyresolver.impl.UserIdempotentKeyResolver;
import cn.qianye.basic.framework.idempotent.core.redis.IdempotentRedisDAO;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import cn.qianye.basic.framework.redis.config.QianyeRedisAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

@AutoConfiguration(after = QianyeRedisAutoConfiguration.class)
public class QianyeIdempotentConfiguration {

    @Bean
    public IdempotentAspect idempotentAspect(List<IdempotentKeyResolver> keyResolvers, IdempotentRedisDAO idempotentRedisDAO) {
        return new IdempotentAspect(keyResolvers, idempotentRedisDAO);
    }

    @Bean
    public IdempotentRedisDAO idempotentRedisDAO(StringRedisTemplate stringRedisTemplate) {
        return new IdempotentRedisDAO(stringRedisTemplate);
    }

    // ========== 各种 IdempotentKeyResolver Bean ==========

    @Bean
    public DefaultIdempotentKeyResolver defaultIdempotentKeyResolver() {
        return new DefaultIdempotentKeyResolver();
    }

    @Bean
    public UserIdempotentKeyResolver userIdempotentKeyResolver() {
        return new UserIdempotentKeyResolver();
    }

    @Bean
    public ExpressionIdempotentKeyResolver expressionIdempotentKeyResolver() {
        return new ExpressionIdempotentKeyResolver();
    }

}
