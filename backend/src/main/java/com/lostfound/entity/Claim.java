package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 认领/归还记录实体 —— 用户对失物/拾物发起认领或归还申请的数据模型
 * 
 * 一条 Claim 对应一次认领（type=0）或归还（type=1）申请。
 * 申请需经管理员审核（通过/驳回），审核通过后触发隐私信息可见和通知。
 * 字段分为数据库持久化字段和联表查询填充字段（标注"联表字段"）。
 * 
 */
@Data
public class Claim {

    /** 申请记录主键 */
    private Long id;

    /** 关联的物品ID */
    private Long itemId;

    /** 申请人用户ID */
    private Long userId;

    /**
     * 申请类型 —— 0：认领（失主认领自己的失物）；1：归还（拾到者归还拾物）
     */
    private Integer type;

    /** 申请描述（申请人编写的理由或说明） */
    private String description;

    /** 申请人联系方式 */
    private String contact;

    /**
     * 审核状态 —— 0：待审核；1：审核通过；2：审核驳回
     */
    private Integer status;

    /** 审核备注（管理员驳回时需填写驳回原因） */
    private String auditRemark;

    /** 审核人ID（管理员用户ID） */
    private Long auditorId;

    /**
     * 交付方式 —— 0：交换联系方式（双方自行联系）；
     * 1：仓库转交（由管理员中转，保护隐私）
     */
    private Integer resolutionType;

    /** 申请时间 */
    private LocalDateTime createTime;

    /** 审核时间 */
    private LocalDateTime auditTime;

    // ========== 以下为联表查询字段，非数据库列 ==========

    /** 申请人真实姓名（联表查询填充） */
    private String applicantName;

    /** 申请人手机号（联表查询填充） */
    private String applicantPhone;

    /** 关联物品标题（联表查询填充） */
    private String itemTitle;

    /** 关联物品类型（联表查询填充，0失物/1拾物） */
    private Integer itemType;

    /** 关联物品当前状态（联表查询填充） */
    private Integer itemStatus;

    /** 关联物品描述（联表查询填充） */
    private String itemDescription;

    /** 关联物品概览图URL（联表查询填充） */
    private String itemOverviewImage;

    /** 关联物品详情图URL（联表查询填充） */
    private String itemDetailImages;

    /** 关联物品的隐私位置（联表查询填充，仅审核通过后可见） */
    private String itemSecretLocation;

    /** 关联物品的隐私时间段（联表查询填充，仅审核通过后可见） */
    private LocalDateTime itemSecretTime;

    /** 关联物品的隐私详情（联表查询填充，仅审核通过后可见） */
    private String itemSecretDetail;

    /** 审核人姓名（联表查询填充） */
    private String auditorName;

    /** 物品发布者手机号（联表查询填充，用于交付联系） */
    private String publisherPhone;

    /** 物品发布者姓名（联表查询填充） */
    private String publisherName;
}
