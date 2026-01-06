package com.ths.umr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 指标路由系统启动类
 * 
 * @author UMR Team
 */
@SpringBootApplication
public class MetricRoutingApplication {

    public static void main(String[] args) {
        SpringApplication.run(MetricRoutingApplication.class, args);
        System.out.println("====================================");
        System.out.println("  Metric Routing System Started!");
        System.out.println("  指标路由系统启动成功!");
        System.out.println("====================================");
    }
}
