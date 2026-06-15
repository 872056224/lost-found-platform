package com.lostfound.dto;

import lombok.Data;
import javax.validation.constraints.*;

/**
 * 归还申请 DTO —— 封装拾物者归还物品时提交的申请信息
 * 
 * 拾物者在看到失物信息后，认为自己拾到的物品与失物匹配时，
 * 通过此 DTO 发起归还申请。与认领申请不同，归还申请的
 * description 字段为可选，因为归还人只需要声明自己持有该物品即可，
 * 核心验证通过涉密信息（secretLocation/secretTime/secretDetail）完成。
 * 
 * 
 * resolutionType 字段让归还人选择交付方式 ——
 * 交换联系方式或仓库转交，提供了灵活的归还途径。
 * 
 */
@Data
public class ReturnApplyDTO {

    /** 要归还的目标物品 ID（即失物发布的记录 ID） */
    @NotNull
    private Long itemId;

    /** 归还人联系方式，用于审核通过后沟通交付事宜 */
    @NotBlank(message="联系方式不能为空")
    private String contact;

    /**
     * 归还说明 —— 可选字段
     * 
     * 归还人可以在此补充描述拾到物品的经过、物品当前状况等。
     * 与认领申请不同，归还申请的验证主要依赖涉密信息匹配，
     * 因此此字段不是必填项。
     * 
     */
    private String description;

    /**
     * 归还人选择的交付方式
     * 
     * 0 —— 交换联系方式，由双方自行协商交付<br>
     * 1 —— 仓库转交，通过平台仓库作为中转站完成物品交接
     * 
     */
    private Integer resolutionType;
}
