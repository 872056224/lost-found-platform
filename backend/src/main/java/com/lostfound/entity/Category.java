package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 物品种类实体 —— 失物/拾物的分类标签
 * 
 * 每个物品必须归属到一个分类（如"电子产品"、"证件"等），
 * 管理员可在后台管理分类并控制排序。
 * 
 */
@Data
public class Category {

    /** 分类主键ID */
    private Integer id;

    /** 分类名称（如"电子产品"、"证件"、"衣物"等） */
    private String name;

    /**
     * 排序序号 —— 序号越小越靠前，用于前端展示顺序控制
     */
    private Integer sortOrder;

    /** 分类创建时间 */
    private LocalDateTime createTime;
}
