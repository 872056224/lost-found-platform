package com.lostfound.service;

import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

/**
 * 阿里云OSS对象存储服务接口 —— 定义图片上传、签名生成、临时访问URL生成等操作
 *
 * 系统中的物品图片、细节图均存储在阿里云OSS中。
 * 签名用于前端直传OSS，临时URL用于后端返回带时效的访问地址。
 */
public interface OssService {

    /**
     * 生成OSS上传签名（用于前端直传OSS）
     *
     * 返回 objectKey（上传路径）和 host（OSS域名），前端凭此信息直接上传文件到OSS，
     * 无需经过后端中转，减少服务器带宽压力。
     *
     * @param type 图片类型（"overview"=概览图，"detail"=细节图）
     * @return {objectKey: 上传路径, host: OSS域名}
     */
    Map<String, String> generateSignature(String type);

    /**
     * 生成OSS临时访问URL（带签名，有效期30分钟）
     *
     * 用于后端验证身份后返回带时效的图片访问地址，防止图片URL被外网直接引用。
     *
     * @param path OSS中文件的路径（objectKey）
     * @return 带有过期时间的签名URL字符串
     */
    String generateAccessUrl(String path);

    /**
     * 后端直接上传文件到OSS
     *
     * 用于服务端上传场景，将 MultipartFile 直接写入OSS并返回访问URL。
     *
     * @param file 上传的文件
     * @param type 图片类型（"overview"=概览图，"detail"=细节图）
     * @return OSS中文件的公开访问URL
     */
    String uploadFile(MultipartFile file, String type);
}
