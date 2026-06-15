package com.lostfound.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.PutObjectRequest;
import com.lostfound.service.OssService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 阿里云 OSS 对象存储服务实现 —— 提供文件上传、签名 URL 生成、上传策略签名
 *
 * 使用阿里云 OSS Java SDK 进行文件上传和预签名 URL 生成。
 * 文件按日期和类型（总览图/细节图）分目录存储：
 *   - items/{yyyyMMdd}/overview/ —— 总览图
 *   - items/{yyyyMMdd}/detail/   —— 细节图
 * 文件名使用 UUID 防止冲突，后缀取自原始文件名（仅允许 jpg/jpeg/png/webp）。
 */
@Service
public class OssServiceImpl implements OssService {

    /** 阿里云 OSS 客户端，由 Spring 容器注入 */
    private final OSS ossClient;
    /** OSS Bucket 名称，从配置文件读取 */
    @Value("${oss.bucket-name}")
    private String bucketName;
    /** OSS Endpoint，从配置文件读取 */
    @Value("${oss.endpoint}")
    private String endpoint;

    public OssServiceImpl(OSS ossClient) { this.ossClient = ossClient; }

    /**
     * 生成上传策略签名（返回 objectKey 和 host）
     *
     * 用于前端直传 OSS 时的签名策略生成。
     *
     * @param type 图片类型（"overview"=总览图, "detail"=细节图）
     * @return 包含 objectKey（上传路径）和 host（上传域名）的 Map
     */
    @Override
    public Map<String, String> generateSignature(String type) {
        // 按日期分目录，便于后续清理和归档
        String dateStr = new SimpleDateFormat("yyyyMMdd").format(new Date());
        // UUID 去横线作为文件名，保证全局唯一
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String ext = "jpg"; // 默认扩展名
        String prefix = "items/" + dateStr + "/" + (type != null && type.equals("detail") ? "detail" : "overview");
        String objectKey = prefix + "/" + uuid + "." + ext;

        Map<String, String> result = new HashMap<>();
        result.put("objectKey", objectKey);
        result.put("host", "https://" + bucketName + "." + endpoint);
        return result;
    }

    /**
     * 生成 OSS 文件的临时访问 URL（签名 URL）
     *
     * 用于私有 Bucket 中的文件访问，通过签名 URL 提供临时（30分钟）有效期的访问链接。
     *
     * @param path OSS 文件的相对路径（objectKey）
     * @return 带签名的临时访问 URL
     */
    @Override
    public String generateAccessUrl(String path) {
        // 30分钟有效期，平衡安全性和用户体验
        Date expiration = new Date(System.currentTimeMillis() + 30 * 60 * 1000);
        URL url = ossClient.generatePresignedUrl(bucketName, path, expiration);
        return url.toString();
    }

    /**
     * 通过服务器端上传文件到 OSS
     *
     * 适用于服务端接收 MultipartFile 后直接上传到 OSS 的场景。
     * 文件按日期和类型分目录存储，后缀名从原始文件名提取并做安全校验，
     * 仅允许 jpg、jpeg、png、webp 四种图片格式，其余统一回退为 jpg。
     *
     * @param file 上传的文件
     * @param type 图片类型（"overview"=总览图, "detail"=细节图）
     * @return 上传成功后的完整 URL
     * @throws RuntimeException 文件读取失败或上传失败时抛出
     */
    @Override
    public String uploadFile(MultipartFile file, String type) {
        try {
            // 按日期组织目录结构，方便运维管理
            String dateStr = new SimpleDateFormat("yyyyMMdd").format(new Date());
            String uuid = UUID.randomUUID().toString().replace("-", "");
            String originalName = file.getOriginalFilename();
            String ext = "jpg"; // 默认扩展名
            if (originalName != null && originalName.contains(".")) {
                ext = originalName.substring(originalName.lastIndexOf(".") + 1).toLowerCase();
                // 安全校验：仅允许图片格式，防止上传恶意文件
                if (!ext.matches("^(jpg|jpeg|png|webp)$")) ext = "jpg";
            }
            String prefix = (type != null && type.equals("detail")) ? "detail" : "overview";
            String objectKey = "items/" + dateStr + "/" + prefix + "/" + uuid + "." + ext;

            // 构建上传请求，通过 ByteArrayInputStream 避免本地落盘
            PutObjectRequest putRequest = new PutObjectRequest(
                bucketName, objectKey,
                new ByteArrayInputStream(file.getBytes())
            );
            ossClient.putObject(putRequest);

            // 拼接公网访问 URL
            String url = "https://" + bucketName + "." + endpoint + "/" + objectKey;
            return url;
        } catch (IOException e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }
    }
}
