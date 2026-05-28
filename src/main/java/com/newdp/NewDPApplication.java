package com.newdp;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAspectJAutoProxy(exposeProxy = true)
@EnableScheduling
@EnableKafka
@MapperScan("com.newdp.mapper")
@SpringBootApplication
public class NewDPApplication {

    public static void main(String[] args) {
        SpringApplication.run(NewDPApplication.class, args);
    }

}
