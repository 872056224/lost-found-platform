package com.lostfound.dto;

import lombok.Data;

/**
 * 物品查询 DTO —— 封装物品列表查询的筛选条件和分页参数
 * 
 * 该 DTO 用于前端传入多条件组合查询，所有字段均为可选。
 * 未传入的字段在 Mapper 层会被忽略（条件不生效），实现灵活的查询组合。
 * 
 * 
 * includeAll 字段专为管理员仓库页面设计：
 * 普通用户只能看到特定状态的物品（如已上架），
 * 管理员设置 includeAll=true 可以查看所有状态的物品（包括下架、已归还等）。
 * 
 */
@Data
public class ItemQueryDTO {

    /** 物品类型 —— 0 失物，1 拾物，null 表示查全部类型 */
    private Integer type;

    /** 物品分类 ID，null 表示不限制分类 */
    private Integer categoryId;

    /**
     * 物品状态 —— 0 待审核，1 已上架，2 已下架，3 已认领，4 已归还
     * null 表示不限制状态（普通用户默认只查已上架）
     */
    private Integer status;

    /** 关键词搜索 —— 对标题和描述进行模糊匹配 */
    private String keyword;

    /** 查询起始日期（yyyy-MM-dd 格式） */
    private String startDate;

    /** 查询截止日期（yyyy-MM-dd 格式） */
    private String endDate;

    /**
     * 是否包含所有状态的物品 —— 管理员专有权限
     * 
     * true 时忽略 status 过滤条件，展示所有状态的物品；
     * 普通用户此字段无效，只展示已上架物品。
     * 
     */
    private Boolean includeAll;

    /** 当前页码，从 1 开始，默认第 1 页 */
    private Integer page = 1;

    /** 每页条数，默认 12 条 */
    private Integer pageSize = 12;
}
