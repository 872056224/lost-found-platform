package com.lostfound.dto;

import lombok.Data;

/**
 * 审核 DTO —— 封装管理员对申请（认领/归还/物品发布）进行审核时的操作数据
 * 
 * 该 DTO 是一个通用的审核数据传输对象，同时服务于以下几种审核场景：
 * 
 *   - 认领申请审核 —— 管理员判断申请人是否为真正的失主
 *   - 归还申请审核 —— 管理员判断归还人是否确实持有该失物
 *   - 物品发布审核 —— 管理员审核物品信息是否合规
 * 
 * 
 * 
 * approved 字段决定审核结果：true 为通过，false 为驳回。
 * 驳回时 remark 字段用于填写驳回原因，告知申请人需要补充或修改什么。
 * resolutionType 仅在审核通过且涉及交付时生效，指定最终交付方式。
 * 
 */
@Data
public class AuditDTO {

    /**
     * 是否审核通过 —— true 通过，false 驳回
     * 
     * 通过：申请进入下一流程（如物品上架、通知双方交付等）<br>
     * 驳回：申请终止，申请人可根据 remark 中的驳回原因修改后重新提交
     * 
     */
    private Boolean approved;

    /**
     * 审核备注/驳回原因
     * 
     * 审核通过时可不填或填写批注信息；
     * 审核驳回时必须填写，告知申请人具体原因。
     * 
     */
    private String remark;

    /**
     * 最终交付方式 —— 审核通过时由管理员确认
     * 
     * 0 —— 交换联系方式，双方自行协商交付<br>
     * 1 —— 仓库转交，通过平台仓库完成物品交接
     * 
     */
    private Integer resolutionType;
}
