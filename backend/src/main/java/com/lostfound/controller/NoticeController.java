package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.entity.Notice;
import com.lostfound.service.NoticeService;
import org.springframework.web.bind.annotation.*;

/**
 * 公告/通知控制器 —— 管理系统公告的增删改查与发布
 * 
 * 公告用于向全体用户展示重要信息（系统维护、使用须知等）。
 * 区分"已发布"和"草稿"状态，前端仅展示已发布的公告。
 * 增删改操作仅管理员可执行，查询操作所有用户可访问。
 * 
 */
@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    /** 公告业务服务 */
    private final NoticeService noticeService;

    public NoticeController(NoticeService s) { this.noticeService = s; }

    /**
     * 获取全部公告（含草稿和已发布）
     * 
     * 供管理后台使用，管理员需看到所有状态的公告以便编辑未发布的内容。
     * 
     * @return 所有公告列表，按创建时间倒序
     */
    @GetMapping
    public Result getAll() { return Result.ok(noticeService.getAll()); }

    /**
     * 获取已发布的公告列表
     * 
     * 供前端公开页面使用，仅返回状态为"已发布"的公告，
     * 避免草稿内容被普通用户看到。
     * 
     * @return 已发布公告列表
     */
    @GetMapping("/published")
    public Result getPublished() { return Result.ok(noticeService.getPublished()); }

    /**
     * 根据ID获取单条公告详情
     * @param id 公告ID
     * @return 公告完整信息（标题、内容、发布时间等）
     */
    @GetMapping("/{id}")
    public Result getById(@PathVariable Long id) { return Result.ok(noticeService.getById(id)); }

    /**
     * 新增公告（管理员操作）
     * @param n 公告信息（标题、内容、状态等）
     * @return 新增的公告对象（含自动生成的ID）
     */
    @PostMapping
    public Result add(@RequestBody Notice n) { return Result.ok(noticeService.add(n)); }

    /**
     * 修改公告（管理员操作）
     * 
     * 通过路径参数传入公告ID，与请求体字段合并后更新。
     * 支持修改标题、内容、发布状态等。
     * 
     * @param id 公告ID
     * @param n 要修改的字段（null字段不更新）
     * @return 更新后的公告对象
     */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody Notice n) {
        // 用路径中的ID覆盖请求体中的ID，防止请求体篡改目标
        n.setId(id);
        return Result.ok(noticeService.update(n));
    }

    /**
     * 删除公告（管理员操作）
     * @param id 公告ID
     * @return 空结果表示成功
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) { noticeService.delete(id); return Result.ok(); }
}
