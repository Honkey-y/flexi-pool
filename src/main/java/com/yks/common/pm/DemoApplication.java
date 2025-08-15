package com.yks.common.pm;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 演示应用主类
 * 展示线程池管理器的各种功能
 */
@Slf4j
@SpringBootApplication
@ComponentScan(basePackages = "com.yks.common.pm")
public class DemoApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

} 