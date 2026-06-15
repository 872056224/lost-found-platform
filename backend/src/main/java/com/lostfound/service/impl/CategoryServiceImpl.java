package com.lostfound.service.impl;

import com.lostfound.entity.Category;
import com.lostfound.mapper.CategoryMapper;
import com.lostfound.service.CategoryService;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 物品分类服务实现 —— 提供分类的增删改查基础操作
 *
 * 分类是物品发布时的必选字段，用于对失物/拾物进行归类索引。
 * 本服务通过 CategoryMapper 与数据库交互，逻辑较薄，仅做透传。
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    /** 分类数据持久层 */
    private final CategoryMapper categoryMapper;

    public CategoryServiceImpl(CategoryMapper m) { this.categoryMapper = m; }

    /**
     * 获取所有分类列表
     *
     * @return 全部分类实体列表，按排序字段升序排列
     */
    @Override
    public List<Category> getAll() {
        return categoryMapper.selectAll();
    }

    /**
     * 新增分类
     *
     * @param c 分类实体（name 必填，sortOrder 可选）
     * @return 入库后带有自增 id 的分类实体
     */
    @Override
    public Category add(Category c) {
        categoryMapper.insert(c);
        return c;
    }

    /**
     * 更新分类信息
     *
     * @param c 分类实体（id 必填，其余字段按需提供）
     * @return 更新后的分类实体
     */
    @Override
    public Category update(Category c) {
        categoryMapper.updateById(c);
        return c;
    }

    /**
     * 删除分类（物理删除）
     *
     * 注意：删除分类不会级联删除该分类下的物品，需由调用方保证数据一致性。
     *
     * @param id 分类主键 ID
     */
    @Override
    public void delete(Integer id) {
        categoryMapper.deleteById(id);
    }
}
