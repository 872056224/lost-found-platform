package com.lostfound.dto;

import lombok.Data;
import javax.validation.constraints.*;
import java.time.LocalDate;

/**
 * 物品发布 DTO —— 封装失物/拾物发布时的全部字段
 * 
 * 该 DTO 同时服务于失物发布（type=0）和拾物发布（type=1）。
 * 两种类型的字段要求有所区别：
 * 
 *   - 失物：overviewImage 可选，detailImages 不需要
 *   - 拾物：overviewImage 和 detailImages 必须提供
 * 
 * 图片相关字段的区别逻辑在 Service 层根据 type 字段进行校验。
 * 
 * 
 * 涉密字段（secretLocation、secretTime、secretDetail）用于失物认领时
 * 由发布者提供的“只有物品真正主人才能回答”的秘密信息，确保认领的准确性。
 * 
 */
@Data
public class ItemPublishDTO {

    /**
     * 物品类型 —— 0 表示失物（寻物启事），1 表示拾物（招领启事）
     */
    @NotNull
    private Integer type;

    /** 物品分类 ID，对应 category 表的主键 */
    @NotNull
    private Integer categoryId;

    /** 物品标题，长度 2-50 字 */
    @NotBlank @Size(min=2, max=50)
    private String title;

    /** 物品描述，长度 10-500 字 */
    @NotBlank @Size(min=10, max=500)
    private String description;

    /** 物品遗失/拾得地点 */
    @NotBlank
    private String location;

    /** 物品遗失/拾得日期 */
    @NotNull
    private LocalDate itemDate;

    /**
     * 物品概览图 URL —— 失物可选，拾物必须
     * 
     * 拾物场景下必须有概览图以便失主辨认物品外观；
     * 失物场景下可选，因为发布者不一定有物品照片。
     * 
     */
    private String overviewImage;

    /**
     * 物品详情图 JSON 数组 —— 拾物必须
     * 
     * 以 JSON 数组字符串形式存储多张图片的 URL，
     * 用于多角度展示物品细节，便于失主进一步确认。
     * 
     */
    private String detailImages;

    /**
     * 涉密地点 —— 只有物品真正主人才能知道的特殊地点信息
     * 
     * 用于认领环节的身份核验，确保归还给真正的失主。
     * 
     */
    @NotBlank
    private String secretLocation;

    /**
     * 涉密时间 —— 只有物品真正主人才能知道的特殊时间信息
     * 
     * 与 secretLocation 配合使用，构成多层秘密验证。
     * 
     */
    @NotBlank
    private String secretTime;

    /**
     * 涉密细节 —— 只有物品真正主人才能知道的物品细节信息，长度 10-300 字
     * 
     * 例如：物品上的特殊标记、内部特征等不便于公开展示的信息。
     * 
     */
    @NotBlank @Size(min=10, max=300)
    private String secretDetail;

    /**
     * 发布者偏好的交付方式 —— 仅拾物场景使用
     * 
     * 0 表示交换联系方式自行交付，1 表示通过仓库转交。
     * 仅拾物发布者需要设置，失物发布时此字段无效。
     * 
     */
    private Integer preferredResolution;
}
