package com.lostfound.service;

import com.lostfound.dto.ItemPublishDTO;
import com.lostfound.dto.ItemQueryDTO;
import com.lostfound.entity.Item;
import java.util.List;
import java.util.Map;

/**
 * 物品服务接口 —— 定义失物/拾物的发布、查询、审核、下架、去重检测、统计等操作
 *
 * 物品是本系统的核心实体，包含失物(type=0)和拾物(type=1)两种类型。
 * 物品发布后需管理员审核通过(status=1)才对外展示。
 */
public interface ItemService {

    /**
     * 发布物品（失物或拾物）
     * @param dto 物品发布信息
     * @return 发布成功后的物品实体
     */
    Item publish(ItemPublishDTO dto);

    /**
     * 获取公开物品列表（分页，支持多条件筛选）
     * @param query 查询条件（类型、分类、状态、关键词、日期范围、分页参数）
     * @return {list: 物品列表, total: 总记录数}
     */
    Map<String,Object> getPublicList(ItemQueryDTO query);

    /**
     * 获取物品公开详情
     * @param id 物品ID
     * @return 物品实体（不含隐藏信息字段）
     */
    Item getPublicDetail(Long id);

    /**
     * 获取物品隐藏信息（加密位置、时间、细节描述等）
     *
     * 仅物品发布者和管理员有权查看。这些信息用于认领/归还时验证身份。
     *
     * @param id 物品ID
     * @return 包含隐藏信息字段的物品实体
     * @throws IllegalArgumentException 当前用户无权查看时抛出
     */
    Item getSecretInfo(Long id);

    /**
     * 获取当前用户发布/认领的物品列表（分页）
     * @param type 物品类型（0=失物，1=拾物，null=全部）
     * @param status 物品状态（0=待审核，1=已审核/展示中，2=已完成，3=已驳回，4=已过期）
     * @param page 页码（从1开始）
     * @param pageSize 每页条数
     * @return {list: 物品列表, total: 总记录数}
     */
    Map<String,Object> getMyList(Integer type, Integer status, int page, int pageSize);

    /**
     * 审核物品（管理员操作）
     *
     * 审核通过后物品的过期时间重置为当前时间+30天，状态变为已审核(1)；
     * 审核驳回后状态变为已驳回(3)。
     *
     * @param id 物品ID
     * @param approved true=通过，false=驳回
     * @param remark 审核备注/驳回原因
     */
    void audit(Long id, boolean approved, String remark);

    /**
     * 下架物品（管理员操作）
     * @param id 物品ID
     */
    void offline(Long id);

    /**
     * 检测重复物品（基于Jaccard关键词相似度）
     *
     * 用于发布前提醒用户该物品可能已被发布，避免重复信息。
     *
     * @param categoryId 分类ID
     * @param title 物品标题
     * @param excludeId 排除的物品ID（编辑时排除自身）
     * @return 相似度 >= 0.6 的可疑重复物品列表
     */
    List<Map<String,Object>> checkDuplicate(Long categoryId, String title, Long excludeId);

    /**
     * 批量过期处理（定时任务，每天凌晨2点执行）
     *
     * 将超过过期时间且状态为已审核(1)的物品批量标记为已过期(4)。
     */
    void batchExpire();

    /**
     * 获取物品状态统计
     * @return 各状态物品数量的统计数据
     */
    List<Map<String,Object>> getStats();

    /**
     * 获取物品细节图签名URL列表（管理员专用）
     *
     * 返回的URL为OSS临时签名URL，有效期30分钟，过期后需重新获取。
     *
     * @param id 物品ID
     * @return OSS签名URL列表
     */
    List<String> getDetailImageUrls(Long id);

    /**
     * 删除物品及其关联数据（管理员操作）
     * @param id 物品ID
     */
    void deleteItem(Long id);

    /**
     * 批量删除物品及其关联数据（管理员操作）
     * @param ids 物品ID列表
     */
    void batchDelete(List<Long> ids);

    /**
     * 删除所有已过期物品及关联数据（管理员操作）
     * @return 删除的数量
     */
    int deleteExpired();
}
