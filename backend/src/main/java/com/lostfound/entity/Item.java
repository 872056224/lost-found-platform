package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 物品实体 —— 失物/拾物信息的核心数据模型
 * 
 * 一条 Item 记录代表一个用户发布的失物（寻物启事）或拾物（招领启事）。
 * 物品从发布到认领/归还需经过管理员审核流程，状态随流程推进而变化。
 * 字段分为两类：数据库持久化字段和联表查询时填充的非数据库字段（标注"非数据库列"）。
 * 
 */
@Data
public class Item {

    /** 物品唯一主键 */
    private Long id;

    /** 发布者用户ID */
    private Long userId;

    /** 所属分类ID（关联 category 表） */
    private Integer categoryId;

    /**
     * 物品类型 —— 0：失物（寻物启事）；1：拾物（招领启事）
     */
    private Integer type;

    /** 物品标题（简短描述，用于列表展示） */
    private String title;

    /** 关键词（逗号分隔，用于搜索匹配） */
    private String keywords;

    /** 物品详细描述 */
    private String description;

    /** 丢失/拾取地点 */
    private String location;

    /** 丢失/拾取日期 */
    private LocalDate itemDate;

    /** 物品概览图URL（列表展示用） */
    private String overviewImage;

    /** 物品详情图URL列表（逗号分隔，可多张） */
    private String detailImages;

    /**
     * 隐私位置 —— 仅审核通过后对匹配的认领人可见，
     * 用于仓库转交模式下的实际交接地点
     */
    private String secretLocation;

    /**
     * 隐私时间段 —— 仓库转交模式下指定的交接时间，
     * 仅审核通过后对匹配的认领人可见
     */
    private LocalDateTime secretTime;

    /**
     * 隐私详情说明 —— 仓库管理员转交时的补充说明，
     * 仅审核通过后对匹配的认领人可见
     */
    private String secretDetail;

    /**
     * 物品状态 ——
     * 0：待审核；1：待认领；2：已完成（已认领/已归还）；
     * 3：已驳回（审核未通过）；4：已过期（超过有效期限无人认领）
     */
    private Integer status;

    /**
     * 发布者偏好的交付方式 —— 0：交换联系方式（双方自行沟通）；
     * 1：仓库转交（通过管理员中转保护双方隐私）
     */
    private Integer preferredResolution;

    /** 发布时间 */
    private LocalDateTime createTime;

    /** 最后更新时间 */
    private LocalDateTime updateTime;

    /**
     * 过期时间 —— 超过该时间且仍无人认领的物品自动变为"已过期"状态，
     * 避免过期失物长期占据列表
     */
    private LocalDateTime expireTime;

    // ========== 以下为联表查询字段，非数据库列 ==========

    /** 发布者用户名（联表查询填充） */
    private String username;

    /** 发布者真实姓名（联表查询填充） */
    private String realName;

    /** 分类名称（联表查询填充，避免前端再查分类表） */
    private String categoryName;
}
