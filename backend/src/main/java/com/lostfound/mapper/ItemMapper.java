package com.lostfound.mapper;

import com.lostfound.entity.Item;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 物品 Mapper —— 失物/拾物物品的核心数据访问接口
 * 
 * 负责物品的 CRUD、多条件分页查询、状态流转、过期处理、
 * 关键词判重以及统计面板数据查询。
 * 
 * 
 * 查询分为两个安全层级：
 * 
 *   - 公开查询：面向所有用户，隐藏敏感字段（秘密地点、秘密时间、秘密细节、细节图）
 *   - 私密查询：仅发布者或管理员可访问，返回完整信息包括隐藏字段
 * 
 * 
 */
@Mapper
public interface ItemMapper {

    /**
     * 多条件分页查询公开物品列表（排除隐藏字段和细节图）
     * 
     * 供首页列表和搜索功能使用。支持按类型（失物/拾物）、分类、
     * 状态、关键词、日期范围筛选，并可排除指定状态（如已驳回、已过期）。
     * 查询结果不包含 secretLocation、secretTime、secretDetail 和 detailImages
     * 四个敏感字段。
     * 
     *
     * @param type            物品类型（0:失物, 1:拾物，null 则查全部）
     * @param categoryId      分类 ID（null 则查全部分类）
     * @param status          物品状态（null 则不过滤）
     * @param keyword         搜索关键词（模糊匹配标题和关键词字段）
     * @param startDate       起始日期（格式 yyyy-MM-dd）
     * @param endDate         截止日期（格式 yyyy-MM-dd）
     * @param excludeStatuses 需排除的状态列表（如排除已驳回、已过期）
     * @param offset          分页偏移量（从第几条开始）
     * @param limit           每页条数
     * @return 物品实体列表（已去除敏感字段）
     */
    List<Item> selectPublicList(@Param("type") Integer type, @Param("categoryId") Integer categoryId,
                                @Param("status") Integer status, @Param("keyword") String keyword,
                                @Param("startDate") String startDate, @Param("endDate") String endDate,
                                @Param("excludeStatuses") List<Integer> excludeStatuses,
                                @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计公开物品查询结果总数
     * 
     * 与 #selectPublicList 使用相同的筛选条件，
     * 仅返回 count 值，供前端分页组件计算总页数。
     * 
     *
     * @param type            物品类型
     * @param categoryId      分类 ID
     * @param status          物品状态
     * @param keyword         搜索关键词
     * @param startDate       起始日期
     * @param endDate         截止日期
     * @param excludeStatuses 需排除的状态列表
     * @return 符合条件的总记录数
     */
    int countPublicList(@Param("type") Integer type, @Param("categoryId") Integer categoryId,
                        @Param("status") Integer status, @Param("keyword") String keyword,
                        @Param("startDate") String startDate, @Param("endDate") String endDate,
                        @Param("excludeStatuses") List<Integer> excludeStatuses);

    /**
     * 查询公开物品详情（排除隐藏字段和细节图）
     * 
     * 用于物品详情页的公开展示，不包含敏感地理位置和时间信息。
     * 
     *
     * @param id 物品 ID
     * @return 物品实体（已去除敏感字段），未找到时返回 null
     */
    Item selectPublicById(@Param("id") Long id);

    /**
     * 查询物品完整信息（含隐藏字段和细节图）
     * 
     * 仅发布者本人或管理员可调用。返回完整物品信息，
     * 包括 secretLocation、secretTime、secretDetail 和 detailImages。
     * 
     *
     * @param id 物品 ID
     * @return 包含敏感字段的完整 Item 实体，未找到时返回 null
     */
    Item selectSecretById(@Param("id") Long id);

    /**
     * 查询我的发布列表（含隐藏字段）
     * 
     * 返回当前用户发布的所有物品，含完整信息。因为是自己发布的物品，
     * 所以不隐藏任何字段。
     * 
     *
     * @param userId 发布者用户 ID
     * @param type   物品类型（可选过滤）
     * @param status 物品状态（可选过滤）
     * @param offset 分页偏移量
     * @param limit  每页条数
     * @return 物品实体列表（含完整字段）
     */
    List<Item> selectMyList(@Param("userId") Long userId, @Param("type") Integer type,
                            @Param("status") Integer status,
                            @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计我的发布总数
     *
     * @param userId 发布者用户 ID
     * @param type   物品类型（可选过滤）
     * @param status 物品状态（可选过滤）
     * @return 符合条件的总记录数
     */
    int countMyList(@Param("userId") Long userId, @Param("type") Integer type,
                    @Param("status") Integer status);

    /**
     * 新增物品
     *
     * @param item 待插入的物品实体
     * @return 受影响的行数
     */
    int insert(Item item);

    /**
     * 更新物品状态
     * 
     * 状态流转：0待审核 -> 1待认领 -> 2已完成 / 3已驳回。
     * 管理员审核操作通过此方法改变物品状态。
     * 
     *
     * @param id     物品 ID
     * @param status 目标状态值
     * @return 受影响的行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 更新物品过期时间
     * 
     * 管理员可延长待认领物品的过期时间，避免物品过早自动过期。
     * 
     *
     * @param id         物品 ID
     * @param expireTime 新的过期时间（格式 yyyy-MM-dd HH:mm:ss）
     * @return 受影响的行数
     */
    int updateExpireTime(@Param("id") Long id, @Param("expireTime") String expireTime);

    /**
     * 批量将超时物品标记为过期
     * 
     * 后台定时任务或手动触发：将所有 expireTime 已过但状态仍为"待认领"的物品
     * 批量更新为"已过期"状态。一次 SQL 完成，避免逐条更新带来的性能问题。
     * 
     *
     * @return 受影响的行数
     */
    int batchExpire();

    /**
     * 查询同分类下的活跃物品关键词（用于判重）
     * 
     * 当用户发布物品时，Service 层调用此方法获取同分类下其他未过期物品的
     * 关键词列表，通过关键词相似度计算判断是否疑似重复发布。
     * 排除自身（excludeId）以避免编辑时误判。
     * 
     *
     * @param categoryId 分类 ID
     * @param excludeId  需排除的物品 ID（通常为当前编辑的物品自身）
     * @return 关键词列表，每项包含 id 和 keywords 字段
     */
    List<Map<String, Object>> selectKeywordsByCategory(@Param("categoryId") Integer categoryId,
                                                       @Param("excludeId") Long excludeId);

    /**
     * 根据主键 ID 删除物品（单条）
     *
     * @param id 物品 ID
     * @return 受影响的行数
     */
    int deleteById(@Param("id") Long id);

    /**
     * 批量删除物品
     * 
     * 管理员批量操作使用 IN 子句一次性删除，减少数据库交互次数。
     * 
     *
     * @param ids 待删除的物品 ID 列表
     * @return 受影响的行数
     */
    int batchDelete(@Param("ids") List<Long> ids);

    /**
     * 删除所有已过期物品
     * 
     * 清理历史数据时使用，根据 expireTime 判断。
     * 
     *
     * @return 受影响的行数
     */
    int deleteExpired();

    /**
     * 按状态统计物品数量
     * 
     * 用于管理后台仪表盘展示各状态下物品数量分布。
     * 返回每行包含 status 和 count 两个字段。
     * 
     *
     * @return 统计结果列表
     */
    List<Map<String, Object>> countByStatus();

    /**
     * 按分类统计物品数量
     * 
     * 用于管理后台展示各分类下物品数量，按类型（失物/拾物）区分。
     * 返回每行包含 categoryId、categoryName 和 count 字段。
     * 
     *
     * @param type 物品类型（0:失物, 1:拾物）
     * @return 统计结果列表
     */
    List<Map<String, Object>> countByCategory(@Param("type") Integer type);
}
