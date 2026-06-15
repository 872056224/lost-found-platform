package com.lostfound.service;

import com.lostfound.dto.ClaimApplyDTO;
import com.lostfound.dto.ReturnApplyDTO;
import com.lostfound.dto.AuditDTO;
import com.lostfound.entity.Claim;
import java.util.List;
import java.util.Map;

/**
 * 认领/归还申请服务接口 —— 定义认领申请、归还申请、管理员审核、申请查询等操作
 *
 * 认领(type=0)：拾取者发现自己物品被发布后申请取回
 * 归还(type=1)：拾取者将捡到的物品归还给失主
 */
public interface ClaimService {

    /**
     * 申请认领物品
     *
     * 用户对他人发布的拾物发起认领申请，需提供描述和联系方式作为验证依据。
     *
     * @param dto 认领申请信息（物品ID、描述、联系方式）
     * @return 创建的认领申请实体
     * @throws IllegalArgumentException 物品不存在、是自己的物品、状态不可认领、或已申请过时抛出
     */
    Claim applyClaim(ClaimApplyDTO dto);

    /**
     * 申请归还物品
     *
     * 拾取者对他人登记的失物发起归还申请，需指定解决方式（交换联系方式或仓库转交）。
     *
     * @param dto 归还申请信息（物品ID、描述、联系方式、解决方式）
     * @return 创建的归还申请实体
     * @throws IllegalArgumentException 物品不存在、是自己的物品、状态不可归还、或已申请过时抛出
     */
    Claim applyReturn(ReturnApplyDTO dto);

    /**
     * 获取待审核申请列表（管理员专用，分页）
     * @param type 申请类型（0=认领，1=归还，null=全部）
     * @param status 审核状态
     * @param page 页码
     * @param pageSize 每页条数
     * @return {list: 申请列表, total: 总记录数}
     */
    Map<String,Object> getAuditList(Integer type, Integer status, int page, int pageSize);

    /**
     * 获取申请审核详情（管理员专用）
     * @param id 申请ID
     * @return 申请详情实体
     */
    Claim getAuditDetail(Long id);

    /**
     * 审核认领/归还申请（管理员操作）
     *
     * 审核通过后自动将对应物品状态更新为已完成(2)，并写入审核日志和操作日志。
     * 交付方式：认领申请使用物品发布人的偏好方式，归还申请使用归还人选择的方式。
     *
     * @param id 申请ID
     * @param dto 审核信息（审核结果、备注、解决方式）
     */
    void audit(Long id, AuditDTO dto);

    /**
     * 获取当前用户的申请列表（分页）
     * @param type 申请类型（0=认领，1=归还，null=全部）
     * @param page 页码
     * @param pageSize 每页条数
     * @return {list: 申请列表, total: 总记录数}
     */
    Map<String,Object> getMyApplications(Integer type, int page, int pageSize);

    /**
     * 根据物品ID列表获取关联的申请记录
     *
     * 用于物品详情页展示该物品收到的认领/归还申请。
     * 根据审核通过后的解决方式替换联系方式字段。
     *
     * @param itemIds 物品ID列表
     * @param ownerUserId 物品发布人ID（用于权限校验）
     * @return 申请记录列表
     */
    List<Claim> getByItemIds(List<Long> itemIds, Long ownerUserId);
}
