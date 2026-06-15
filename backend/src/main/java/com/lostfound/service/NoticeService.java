package com.lostfound.service;

import com.lostfound.entity.Notice;
import java.util.List;

/**
 * 公告服务接口 —— 定义系统公告的增删改查操作
 *
 * 公告用于向用户发布系统通知、使用说明、规则变更等信息。
 */
public interface NoticeService {

    /**
     * 获取已发布的最新公告（首页展示用）
     * @return 最近发布的前N条公告
     */
    List<Notice> getPublished();

    /**
     * 获取所有公告（管理员后台管理用）
     * @return 全部公告列表
     */
    List<Notice> getAll();

    /**
     * 根据ID获取公告详情
     * @param id 公告ID
     * @return 公告实体
     */
    Notice getById(Long id);

    /**
     * 新增公告
     * @param notice 公告实体（title、content 必填）
     * @return 入库后的公告实体
     */
    Notice add(Notice notice);

    /**
     * 更新公告
     * @param notice 公告实体（id 必填）
     * @return 更新后的公告实体
     */
    Notice update(Notice notice);

    /**
     * 删除公告（物理删除）
     * @param id 公告ID
     */
    void delete(Long id);
}
