package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 操作日志实体 —— 记录用户在系统中的关键业务操作
 * 
 * 与 AuditLog（审核日志）不同，OperationLog 记录的是用户侧的操作行为，
 * 如发布物品、发起认领、修改信息等，覆盖更广泛的业务动作。
 * 该日志用于行为审计、问题排查和用户行为分析。
 * 每条日志记录操作人、操作类型、操作对象及操作详情。
 * 
 */
@Data
public class OperationLog {

    /** 日志主键 */
    private Long id;

    /** 操作人用户ID */
    private Long operatorId;

    /** 操作人姓名（冗余字段，避免联表查询） */
    private String operatorName;

    /**
     * 操作大类 —— 如"发布物品"、"发起认领"、"修改资料"、
     * "发布公告"、"审核操作"等
     */
    private String operationType;

    /**
     * 操作目标类型 —— 如"Item"（物品）、"Claim"（认领）、
     * "Notice"（公告）、"User"（用户）等，用于快速过滤
     */
    private String targetType;

    /** 关联的物品ID（当操作涉及物品时填充） */
    private Long itemId;

    /** 关联的物品标题（冗余字段，方便日志列表展示） */
    private String itemTitle;

    /** 关联的认领/归还记录ID（当操作涉及认领时填充） */
    private Long claimId;

    /** 具体动作 —— 如"创建"、"更新"、"删除"、"通过"、"驳回" */
    private String action;

    /** 交付方式（仅认领/归还相关操作时填充） */
    private String resolutionType;

    /** 操作备注或补充说明 */
    private String remark;

    /** 操作时间 */
    private LocalDateTime createTime;
}
