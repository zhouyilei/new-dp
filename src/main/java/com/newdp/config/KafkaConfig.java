package com.newdp.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaConfig {

    public static final String SECKILL_ORDER_TOPIC = "seckill-order";
    public static final String SECKILL_ORDER_DLT_TOPIC = "seckill-order-dlt";
    public static final String CACHE_DELETE_RETRY_TOPIC = "cache-delete-retry";
    public static final String CACHE_DELETE_RETRY_DLT_TOPIC = "cache-delete-retry-dlt";

    @Bean
    public NewTopic seckillOrderTopic() {
        return new NewTopic(SECKILL_ORDER_TOPIC, 3, (short) 3);
    }

    @Bean
    public NewTopic seckillOrderDltTopic() {
        return new NewTopic(SECKILL_ORDER_DLT_TOPIC, 3, (short) 3);
    }

    @Bean
    public NewTopic cacheDeleteRetryTopic() {
        return new NewTopic(CACHE_DELETE_RETRY_TOPIC, 3, (short) 3);
    }

    @Bean
    public NewTopic cacheDeleteRetryDltTopic() {
        return new NewTopic(CACHE_DELETE_RETRY_DLT_TOPIC, 3, (short) 3);
    }
}
