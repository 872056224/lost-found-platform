package com.lostfound.mapper;

import com.lostfound.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

/**
 * 分类 Mapper —— 物品分类的 CRUD 操作接口
 * 
 * 管理失物/拾物分类数据（如"电子产品""证件"等），
 * 支持分类的增删改查及统计。分类在物品发布时作为
 * 关键筛选维度，帮助用户快速定位相关物品。
 * 
 */
@Mapper
public interface CategoryMapper {

    /**
     * 查询全部分类
     * 
     * 返回所有分类记录，按 sortOrder 排序，用于前端分类下拉框渲染。
     * 
     *
     * @return 分类实体列表，无数据时返回空列表
     */
    List<Category> selectAll();

    /**
     * 根据主键 ID 查询单个分类
     *
     * @param id 分类主键 ID
     * @return 匹配的 Category 实体，未找到时返回 null
     */
    Category selectById(Integer id);

    /**
     * 新增分类
     *
     * @param category 待插入的分类实体
     * @return 受影响的行数
     */
    int insert(Category category);

    /**
     * 根据主键 ID 更新分类信息
     *
     * @param category 包含待更新字段的分类实体（id 字段必填）
     * @return 受影响的行数
     */
    int updateById(Category category);

    /**
     * 根据主键 ID 删除分类
     * 
     * 物理删除，删除前应在 Service 层检查该分类下是否有关联物品，
     * 避免出现悬空引用。
     * 
     *
     * @param id 待删除的分类 ID
     * @return 受影响的行数
     */
    int deleteById(Integer id);

    /**
     * 统计分类总数
     *
     * @return 分类总记录数
     */
    int count();
}
