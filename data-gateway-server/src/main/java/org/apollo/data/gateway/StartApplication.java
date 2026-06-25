package org.apollo.data.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * description: 应用启动类
 *
 * @author zhouxinlei
 * @since 2023-02-14 09:36:45
 */
@SpringBootApplication(exclude = {MongoAutoConfiguration.class})
@EnableScheduling
public class StartApplication {

    public static void main(String[] args) {
        SpringApplication.run(StartApplication.class, args);
    }

}
