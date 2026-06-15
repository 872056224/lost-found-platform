package com.lostfound.mapper;

import com.lostfound.entity.Claim;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 认领 Mapper —— 物品认领/归还申请的数据访问接口
 * 
 * 负责认领记录的 CRUD 与审核流程管理。认领流程中，
 * 用户向已被管理员通过的物品发起认领（或归还）申请，
 * 管理员审核后决定通过或驳回。申请记录与物品和用户关联，
 * 同一用户对同一物品只能发起一次申请。
 * 
 */
@Mapper
public interface ClaimMapper {

    /**
     * 管理员：认领审核列表（含隐藏信息+细节图）
     * 
     * 返回待审核/已审核的认领申请列表，关联物品表获取完整信息
     * （包括 secretLocation、detailImages 等），供管理员审核决策。
     * 
     *
     * @param type   申请类型（0:认领, 1:归还，null 则查全部）
     * @param status 审核状态（0:待审核, 1:通过, 2:驳回，null 则查全部）
     * @param offset 分页偏移量
     * @param limit  每页条数
     * @return 认领记录列表（含物品隐藏信息）
     */
    List<Claim> selectAuditList(@Param("type") Integer type, @Param("status") Integer status,
                                @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计管理员审核列表总数
     *
     * @param type   申请类型
     * @param status 审核状态
     * @return 符合条件的总记录数
     */
    int countAuditList(@Param("type") Integer type, @Param("status") Integer status);

    /**
     * 用户：我的申请列表
     * 
     * 返回当前用户发起的所有认领/归还申请，含关联物品的基本信息。
     * 
     *
     * @param userId 当前用户 ID
     * @param type   申请类型（0:认领, 1:归还，null 则查全部）
     * @param offset 分页偏移量
     * @param limit  每页条数
     * @return 申请记录列表
     */
    List<Claim> selectMyApplications(@Param("userId") Long userId, @Param("type") Integer type,
                                     @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计我的申请总数
     *
     * @param userId 当前用户 ID
     * @param type   申请类型
     * @return 符合条件的总记录数
     */
    int countMyApplications(@Param("userId") Long userId, @Param("type") Integer type);

    /**
     * 根据主键 ID 查询认领记录（基础信息）
     *
     * @param id 认领记录 ID
     * @return 匹配的 Claim 实体，未找到时返回 null
     */
    Claim selectById(@Param("id") Long id);

    /**
     * 查询认领审核详情（含物品隐藏信息）
     * 
     * 用于管理员审核时查看完整信息，关联物品表获取
     * secretLocation、detailImages 等敏感字段。
     * 
     *
     * @param id 认领记录 ID
     * @return 包含物品隐藏信息的 Claim 实体
     */
    Claim selectAuditDetail(@Param("id") Long id);

    /**
     * 新增认领/归还申请
     * 
     * 用户提交申请时，Service 层会先通过 #countByItemAndUser
     * 检查是否重复申请，确保同一用户对同一物品最多有一条申请记录。
     * 
     *
     * @param claim 待插入的认领实体
     * @return 受影响的行数
     */
    int insert(Claim claim);

    /**
     * 审核认领/归还申请
     * 
     * 管理员操作，将申请状态从"待审核"变更为"通过"或"驳回"，
     * 同时记录审核意见、审核人和处理方式。
     * 
     *
     * @param id             认领记录 ID
     * @param status         审核结果（1:通过, 2:驳回）
     * @param auditRemark    审核意见/备注
     * @param auditorId      审核人（管理员）ID
     * @param resolutionType 最终交付方式（0:交换联系方式, 1:仓库转交）
     * @return 受影响的行数
     */
    int audit(@Param("id") Long id, @Param("status") Integer status,
              @Param("auditRemark") String auditRemark, @Param("auditorId") Long auditorId,
              @Param("resolutionType") Integer resolutionType);

    /**
     * 根据物品 ID 列表批量查询认领记录
     * 
     * 用于删除物品前的关联检查，或批量导出时获取关联申请数据。
     * 
     *
     * @param itemIds 物品 ID 列表
     * @return 关联的认领记录列表
     */
    List<Claim> selectByItemIds(@Param("itemIds") List<Long> itemIds);

    /**
     * 根据物品 ID 删除关联的认领记录
     * 
     * 删除物品时联动清理其下的所有认领申请。
     * 
     *
     * @param itemId 物品 ID
     * @return 受影响的行数
     */
    int deleteByItemId(@Param("itemId") Long itemId);

    /**
     * 检查用户是否已对该物品发起过申请（防重复提交）
     * 
     * 同一用户不能对同一物品重复发起认领/归还申请。
     * 返回 0 表示未申请过，大于 0 表示已存在申请记录。
     * 
     *
     * @param itemId 物品 ID
     * @param userId 用户 ID
     * @return 已有的申请记录数（0 或 1）
     */
    int countByItemAndUser(@Param("itemId") Long itemId, @Param("userId") Long userId);
}
