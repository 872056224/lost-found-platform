package com.lostfound.service.impl;

import com.lostfound.entity.Notice;
import com.lostfound.mapper.NoticeMapper;
import com.lostfound.security.UserContext;
import com.lostfound.service.NoticeService;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 系统公告服务实现 —— 公告的发布、查询、更新、删除
 *
 * 公告用于向用户展示平台通知、使用须知、系统更新等信息。
 * 支持已发布公告的公开查询和后台管理员的完整 CRUD 操作。
 */
@Service
public class NoticeServiceImpl implements NoticeService {

    /** 公告数据持久层 */
    private final NoticeMapper noticeMapper;

    public NoticeServiceImpl(NoticeMapper m) { this.noticeMapper = m; }

    /**
     * 获取已发布的最新公告（前端展示用）
     *
     * 仅返回 status=1（已发布）的公告，最多返回5条，按发布时间倒序排列。
     *
     * @return 已发布公告列表（最多5条）
     */
    @Override
    public List<Notice> getPublished() {
        return noticeMapper.selectPublished(5);
    }

    /**
     * 获取全部公告（管理后台用，含未发布和已发布）
     *
     * @return 全量公告列表
     */
    @Override
    public List<Notice> getAll() {
        return noticeMapper.selectAll();
    }

    /**
     * 按 ID 获取公告详情
     *
     * @param id 公告主键 ID
     * @return 公告实体，不存在返回 null
     */
    @Override
    public Notice getById(Long id) {
        return noticeMapper.selectById(id);
    }

    /**
     * 新增公告
     *
     * 自动将当前登录用户设为发布者，用于记录公告来源。
     *
     * @param n 公告实体（title 和 content 必填）
     * @return 入库后的公告实体
     */
    @Override
    public Notice add(Notice n) {
        // 记录发布人，便于后续追溯
        n.setPublisherId(UserContext.getUserId());
        noticeMapper.insert(n);
        return n;
    }

    /**
     * 更新公告
     *
     * @param n 公告实体（id 必填，其余字段按需提供）
     * @return 更新后的公告实体
     */
    @Override
    public Notice update(Notice n) {
        noticeMapper.updateById(n);
        return n;
    }

    /**
     * 删除公告（物理删除）
     *
     * @param id 公告主键 ID
     */
    @Override
    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }
}
