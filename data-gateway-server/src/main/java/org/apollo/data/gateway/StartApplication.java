package org.apollo.data.gateway;

import com.github.lianjiatech.retrofit.spring.boot.core.RetrofitScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * description: 应用启动类
 *
 * @author zhouxinlei
 * @since 2023-02-14 09:36:45
 */
@SpringBootApplication
@RetrofitScan(basePackages = {"org.apollo.data.gateway.infrastructure.framework.client"})
public class StartApplication {

    public static void main(String[] args) {
        SpringApplication.run(StartApplication.class, args);
    }

}
