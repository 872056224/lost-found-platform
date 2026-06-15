package com.lostfound.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云对象存储（OSS）配置 —— 初始化 OSS 客户端 Bean
 * 
 * 失物招领系统中的物品图片需要上传到云端存储，本配置从
 * application.yml 读取 OSS 连接参数，创建全局唯一的
 * OSS 客户端实例，供业务层（如 OSSService）直接注入使用。
 * 
 * 配置键：oss.endpoint、oss.access-key-id、
 * oss.access-key-secret
 */
@Configuration
public class OssConfig {

    /** OSS 服务端点地址，如 oss-cn-hangzhou.aliyuncs.com */
    @Value("${oss.endpoint}")
    private String endpoint;

    /** 阿里云 RAM 访问密钥 ID */
    @Value("${oss.access-key-id}")
    private String accessKeyId;

    /** 阿里云 RAM 访问密钥 Secret */
    @Value("${oss.access-key-secret}")
    private String accessKeySecret;

    /**
     * 创建并注册 OSS 客户端 Bean
     * 
     * 使用 Builder 模式构建客户端，三个参数（endpoint、accessKeyId、
     * accessKeySecret）均来自配置文件，不在代码中硬编码，
     * 保证密钥安全且便于环境切换。
     * 
     * 该 Bean 为 Spring 容器管理的单例，整个应用生命周期内
     * 复用同一个 OSS 连接，避免重复创建带来的资源开销。
     *
     * @return 已配置好凭证的 OSS 客户端实例
     */
    @Bean
    public OSS ossClient() {
        // OSSClientBuilder.build() 传递 endpoint + AK/SK，返回可操作的 OSS 客户端
        return new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
    }
}
