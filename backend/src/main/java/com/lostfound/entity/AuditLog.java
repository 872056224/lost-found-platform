package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 审核日志实体 —— 记录管理员对物品发布和认领/归还申请的每一次审核操作
 * 
 * 审核日志是不可变的审计记录，用于追溯管理员的所有审批行为。
 * 每一条日志记录一次审核操作（通过或驳回），包含操作人、被审核对象、操作类型、备注等信息。
 * 覆盖的审核场景包括：物品发布审核、物品下架、认领审核、归还审核。
 * 
 */
@Data
public class AuditLog {

    /** 日志主键 */
    private Long id;

    /** 被审核的物品ID */
    private Long itemId;

    /** 审核人ID（管理员用户ID） */
    private Long auditorId;

    /**
     * 审核动作类型 ——
     * 0：通过物品发布；1：驳回物品发布；2：下架物品；
     * 3：通过认领申请；4：驳回认领申请；5：通过归还申请；6：驳回归还申请
     */
    private Integer action;

    /** 审核备注（驳回时需填写驳回原因） */
    private String remark;

    /** 审核操作时间 */
    private LocalDateTime createTime;
}
