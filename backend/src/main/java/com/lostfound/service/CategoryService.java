package com.lostfound.service;

import com.lostfound.entity.Category;
import java.util.List;

/**
 * 物品分类服务接口 —— 定义分类的增删改查操作
 *
 * 分类用于对失物/拾物进行归类索引，是物品发布时的必选字段。
 */
public interface CategoryService {

    /**
     * 获取所有分类列表
     * @return 全部分类实体，按排序字段升序排列
     */
    List<Category> getAll();

    /**
     * 新增分类
     * @param category 分类实体（name 必填）
     * @return 入库后带有自增 id 的分类实体
     */
    Category add(Category category);

    /**
     * 更新分类信息
     * @param category 分类实体（id 必填）
     * @return 更新后的分类实体
     */
    Category update(Category category);

    /**
     * 删除分类（物理删除）
     * @param id 分类主键 ID
     */
    void delete(Integer id);
}
