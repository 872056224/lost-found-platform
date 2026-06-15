package com.lostfound;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 失物招领平台 Spring Boot 应用启动入口。
 * 
 * 职责：通过 SpringApplication 引导启动 Spring Boot 应用容器，
 * 并启用定时任务调度（如物品过期提醒等周期任务）。
 * 
 */
@SpringBootApplication
@EnableScheduling // 开启 Spring 定时任务支持，用于后台调度（如失物超期标记、清理等）
public class LostFoundApplication {

    /**
     * 应用主入口方法，启动嵌入式 Servlet 容器并初始化整个 Spring 上下文。
     *
     * @param args 命令行启动参数（通常为空，也可通过 --server.port 等覆盖配置）
     */
    public static void main(String[] args) {
        SpringApplication.run(LostFoundApplication.class, args);
    }
}
