package com.lostfound.dto;

import lombok.Data;
import javax.validation.constraints.*;

/**
 * 认领申请 DTO —— 封装失主认领物品时提交的申请信息
 * 
 * 失主在看到拾物信息后，通过此 DTO 提交认领申请。
 * description 字段要求 10-300 字，用于描述物品的非外观特征
 * （如内部细节、特殊标记等），帮助审核人员判断申请人的真实性。
 * 
 * 
 * 为什么不直接用外观描述：外观信息在物品发布时已公开展示，
 * 任何人都能看到。要求申请人提供 非外观 描述，是为了筛选出
 * 真正接触过该物品的人，降低冒领风险。
 * 
 */
@Data
public class ClaimApplyDTO {

    /** 要认领的物品 ID */
    @NotNull
    private Long itemId;

    /**
     * 非外观描述 —— 10-300 字
     * 
     * 申请人需要描述物品的非公开特征，
     * 例如内部结构、特殊磨损、自定义标记等。
     * 这些信息不会与物品发布的公开描述重复，
     * 是判断申请人是否真正接触过物品的关键依据。
     * 
     */
    @NotBlank @Size(min=10, max=300, message="非外观描述10-300字")
    private String description;

    /** 申请人联系方式，用于审核通过后沟通交付事宜 */
    @NotBlank(message="联系方式不能为空")
    private String contact;
}
