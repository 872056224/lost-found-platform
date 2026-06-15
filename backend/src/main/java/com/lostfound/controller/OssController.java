package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.service.OssService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 对象存储（OSS）控制器 —— 处理文件上传、签名生成、临时访问URL获取
 * 
 * 系统中的图片（物品封面、详情图、用户头像等）统一通过阿里云/兼容OSS存储。
 * 前端通过签名直传方式将文件上传到OSS，再由本接口生成访问URL，
 * 以此减轻服务器带宽压力并提高上传效率。
 * 
 */
@RestController
@RequestMapping("/api/oss")
public class OssController {

    /** OSS业务服务 */
    private final OssService ossService;

    public OssController(OssService s) { this.ossService = s; }

    /**
     * 获取OSS直传签名
     * 
     * 前端使用此签名直接上传文件到OSS，无需经过后端服务器中转，
     * 大幅降低服务器带宽消耗、提升上传速度。
     * 签名按上传目录类型（overview/item/avatar等）区分，
     * 便于OSS端按目录管理文件。
     * 
     * @param type 上传目录类型标识，默认 "overview"
     * @return 签名信息Map（包含accessKeyId、policy、signature、dir等）
     */
    @GetMapping("/signature")
    public Result getSignature(@RequestParam(defaultValue = "overview") String type) {
        Map<String, String> sig = ossService.generateSignature(type);
        return Result.ok(sig);
    }

    /**
     * 根据OSS文件路径生成临时访问URL
     * 
     * 私有Bucket中的文件无法直接通过公开URL访问，
     * 需生成带签名的临时URL，默认有效期由OSS配置决定。
     * 
     * @param path OSS文件路径（key）
     * @return 带签名的临时访问URL
     */
    @GetMapping("/url")
    public Result getUrl(@RequestParam String path) {
        return Result.ok(ossService.generateAccessUrl(path));
    }

    /**
     * 通过后端服务器中转上传文件到OSS
     * 
     * 备用上传方式：文件先上传到后端服务器，再由后端转发到OSS。
     * 适用于小文件上传或无法使用前端直传签名的场景。
     * 大文件建议使用签名直传方式（/signature接口）。
     * 
     * @param file 上传的文件
     * @param type 上传目录类型，默认 "overview"
     * @return 文件在OSS上的访问URL
     */
    @PostMapping("/upload")
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "overview") String type) {
        String url = ossService.uploadFile(file, type);
        return Result.ok(url);
    }
}
