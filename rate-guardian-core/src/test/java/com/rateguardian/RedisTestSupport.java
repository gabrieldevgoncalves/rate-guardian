package com.rateguardian;

import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;

public final class RedisTestSupport {

    private RedisTestSupport() {
    }

    public static GenericContainer<?> redisContainer() {
        return new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);
    }

    public static StringRedisTemplate template(GenericContainer<?> redis) {
        LettuceConnectionFactory factory =
                new LettuceConnectionFactory(redis.getHost(), redis.getMappedPort(6379));
        factory.afterPropertiesSet();
        factory.start();
        StringRedisTemplate template = new StringRedisTemplate(factory);
        template.afterPropertiesSet();
        return template;
    }

    public static void flush(StringRedisTemplate template) {
        template.getRequiredConnectionFactory().getConnection().serverCommands().flushAll();
    }
}
