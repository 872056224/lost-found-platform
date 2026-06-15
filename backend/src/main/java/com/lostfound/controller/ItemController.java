package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.dto.ItemPublishDTO;
import com.lostfound.dto.ItemQueryDTO;
import com.lostfound.entity.Item;
import com.lostfound.service.ItemService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.*;

/**
 * 物品控制器 —— 处理物品的发布、查询、审核、下架、删除等操作
 * 
 * 物品是失物招领系统的核心实体，支持失物招领和寻物启事两种类型。
 * 公开接口无需登录，审核/下架/删除等管理操作需管理员权限。
 * 
 */
@RestController
@RequestMapping("/api/items")
public class ItemController {

    /** 物品业务服务 */
    private final ItemService itemService;

    public ItemController(ItemService itemService) { this.itemService = itemService; }

    /**
     * 发布物品（失物招领或寻物启事）
     * 
     * 发布后状态为"待审核"，需管理员审核通过才会在前端公开展示，
     * 以此防止不良信息直接暴露给用户。
     * 
     * @param dto 物品发布信息（标题、分类、类型、描述、图片等）
     * @return 发布结果，包含已创建的物品对象
     */
    @PostMapping
    public Result publish(@Valid @RequestBody ItemPublishDTO dto) {
        Item item = itemService.publish(dto);
        return Result.ok("发布成功，等待管理员审核", item);
    }

    /**
     * 公开物品列表查询（带多条件筛选与分页）
     * 
     * 只返回已审核通过的物品，保证前端列表不出现未审核内容。
     * 
     * @param query 查询条件（分类、类型、关键字、日期范围、分页参数等）
     * @return 分页结果，包含物品列表和总条数
     */
    @GetMapping
    public Result getList(ItemQueryDTO query) {
        return Result.ok(itemService.getPublicList(query));
    }

    /**
     * 查询物品公开详情
     * @param id 物品ID
     * @return 物品详情（不含敏感字段如联系方式）
     */
    @GetMapping("/{id}")
    public Result getDetail(@PathVariable Long id) {
        return Result.ok(itemService.getPublicDetail(id));
    }

    /**
     * 获取物品的保密信息（如联系方式）
     * 
     * 仅物品发布者本人或管理员可查看，用于认领/归还场景下联系对方。
     * 
     * @param id 物品ID
     * @return 保密信息（联系人、电话等）
     */
    @GetMapping("/{id}/secret")
    public Result getSecret(@PathVariable Long id) {
        return Result.ok(itemService.getSecretInfo(id));
    }

    /**
     * 获取物品详情页的图片列表
     * 
     * 详情图片与封面图分开存储，单独接口便于前端按需加载。
     * 
     * @param id 物品ID
     * @return 详情图片URL列表
     */
    @GetMapping("/{id}/detail-images")
    public Result getDetailImages(@PathVariable Long id) {
        return Result.ok(itemService.getDetailImageUrls(id));
    }

    /**
     * 查询当前用户发布的物品列表
     * 
     * 当前用户从JWT Token上下文中获取，无需手动传userId，
     * 避免越权查看他人数据。
     * 
     * @param page 页码，默认1
     * @param pageSize 每页条数，默认12
     * @param type 物品类型（可选筛选）
     * @param status 审核状态（可选筛选）
     * @return 当前用户物品的分页列表
     */
    @GetMapping("/my")
    public Result getMyItems(@RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "12") int pageSize,
                              @RequestParam(required = false) Integer type,
                              @RequestParam(required = false) Integer status) {
        return Result.ok(itemService.getMyList(type, status, page, pageSize));
    }

    /**
     * 管理员审核物品
     * 
     * 审核通过后物品才在前端公开展示；驳回时可附带原因备注，
     * 便于发布者了解被拒原因后修改重提。
     * 
     * @param id 物品ID
     * @param approved 是否通过
     * @param remark 审核备注（驳回时建议填写原因）
     * @return 审核结果
     */
    @PutMapping("/{id}/audit")
    public Result audit(@PathVariable Long id,
                         @RequestParam boolean approved,
                         @RequestParam(required = false) String remark) {
        itemService.audit(id, approved, remark);
        return Result.ok(approved ? "审核通过" : "已驳回");
    }

    /**
     * 下架物品（发布者本人或管理员操作）
     * 
     * 下架后物品不再公开展示，但数据保留，支持后续恢复。
     * 
     * @param id 物品ID
     * @return 下架结果
     */
    @PutMapping("/{id}/offline")
    public Result offline(@PathVariable Long id) {
        itemService.offline(id);
        return Result.ok("已下架");
    }

    /**
     * 检查是否存在疑似重复物品
     * 
     * 在用户提交发布前调用，根据同分类下标题相似度判断，
     * 减少重复发布、方便物品认领匹配。
     * 
     * @param body 包含 categoryId（分类ID）、title（标题）、excludeId（排除自身ID，编辑场景）
     * @return 疑似重复的物品列表
     */
    @PostMapping("/check-duplicate")
    public Result checkDuplicate(@RequestBody Map<String, Object> body) {
        Long categoryId = Long.valueOf(body.get("categoryId").toString());
        String title = (String) body.get("title");
        // 编辑场景下需排除当前物品自身，避免把自己匹配为重复
        Long excludeId = body.containsKey("excludeId") ? Long.valueOf(body.get("excludeId").toString()) : null;
        List<Map<String, Object>> duplicates = itemService.checkDuplicate(categoryId, title, excludeId);
        return Result.ok(duplicates);
    }

    /**
     * 获取物品统计信息
     * 
     * 用于管理后台仪表盘展示：各状态物品数量、分类分布等汇总数据。
     * 
     * @return 统计数据Map
     */
    @GetMapping("/stats")
    public Result getStats() {
        return Result.ok(itemService.getStats());
    }

    /**
     * 删除单个物品
     * 
     * 管理员或物品发布者可执行，物理删除后数据不可恢复。
     * 
     * @param id 物品ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result deleteItem(@PathVariable Long id) {
        itemService.deleteItem(id);
        return Result.ok("已删除");
    }

    /**
     * 批量删除物品
     * 
     * 管理员批量清理功能，一次请求完成多条删除，减少网络开销。
     * 
     * @param ids 要删除的物品ID列表
     * @return 批量删除结果
     */
    @PostMapping("/batch-delete")
    public Result batchDelete(@RequestBody List<Long> ids) {
        itemService.batchDelete(ids);
        return Result.ok("批量删除完成");
    }

    /**
     * 清除所有已过期的物品
     * 
     * 定时任务或管理员手动触发，清理超过有效期的物品记录，
     * 保持数据库整洁、减少无效数据干扰。
     * 
     * @return 清除结果，包含被清除的物品数量
     */
    @DeleteMapping("/expired")
    public Result deleteExpired() {
        int cnt = itemService.deleteExpired();
        return Result.ok("已清除" + cnt + "件过期物品");
    }
}
