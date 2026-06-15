package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.entity.Category;
import com.lostfound.service.CategoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 物品分类控制器 —— 管理物品分类的增删改查
 * 
 * 分类是物品的基础属性，用于物品归类与筛选。
 * 所有用户可查看分类列表，增删改操作仅管理员可执行。
 * 
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    /** 分类业务服务 */
    private final CategoryService categoryService;

    public CategoryController(CategoryService s) { this.categoryService = s; }

    /**
     * 获取所有分类列表
     * 
     * 返回所有可用分类，供物品发布时选择、前端筛选栏展示。
     * 
     * @return 分类列表，按排序字段升序排列
     */
    @GetMapping
    public Result getAll() { return Result.ok(categoryService.getAll()); }

    /**
     * 新增分类（管理员操作）
     * @param c 分类信息（名称、排序号等）
     * @return 新增的分类对象（含自动生成的ID）
     */
    @PostMapping
    public Result add(@RequestBody Category c) { return Result.ok(categoryService.add(c)); }

    /**
     * 修改分类信息（管理员操作）
     * 
     * 通过路径参数传入分类ID，与请求体中的其他字段合并后更新。
     * 
     * @param id 分类ID
     * @param c 要修改的分类字段（null字段不更新）
     * @return 更新后的分类对象
     */
    @PutMapping("/{id}")
    public Result update(@PathVariable Integer id, @RequestBody Category c) {
        // 用路径中的ID覆盖请求体中的ID，防止请求体篡改目标
        c.setId(id);
        return Result.ok(categoryService.update(c));
    }

    /**
     * 删除分类（管理员操作）
     * 
     * 删除前需确保该分类下没有关联的物品，否则会因外键约束失败。
     * 
     * @param id 分类ID
     * @return 空结果表示成功
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) { categoryService.delete(id); return Result.ok(); }
}
