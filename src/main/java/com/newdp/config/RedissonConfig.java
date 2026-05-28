package com.newdp.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonConfig {

    private static final String REDIS_ADDRESS = "redis://" +
            System.getenv().getOrDefault("REDIS_HOST", "localhost") + ":" +
            System.getenv().getOrDefault("REDIS_PORT", "6379");
    private static final String REDIS_PASSWORD =
            System.getenv().getOrDefault("REDIS_PASSWORD", "123321");

    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer().setAddress(REDIS_ADDRESS).setPassword(REDIS_PASSWORD);
        return Redisson.create(config);
    }
}
