package com.lostfound.service.impl;

import com.lostfound.dto.ClaimApplyDTO;
import com.lostfound.dto.ReturnApplyDTO;
import com.lostfound.dto.AuditDTO;
import com.lostfound.entity.Claim;
import com.lostfound.entity.AuditLog;
import com.lostfound.entity.OperationLog;
import com.lostfound.entity.User;
import com.lostfound.mapper.ClaimMapper;
import com.lostfound.mapper.ItemMapper;
import com.lostfound.mapper.AuditLogMapper;
import com.lostfound.mapper.UserMapper;
import com.lostfound.security.UserContext;
import com.lostfound.service.ClaimService;
import com.lostfound.service.OperationLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 认领/归还申请服务实现 —— 处理物品认领、归还申请、审核及联系方式协调
 *
 * 认领(type=0)：拾主找到失物后，失主主动申请认领自己的物品。
 * 归还(type=1)：拾主捡到物品后，失主可申请归还（拾主已发布拾物的情况）。
 * 审核通过后，系统根据交付方式决定双方看到谁的联系方式：
 *   - 交换联系方式(0)：双方互相看到对方的真实电话
 *   - 仓库转交(1)：双方只能看到管理员电话，由管理员居中协调
 */
@Service
public class ClaimServiceImpl implements ClaimService {

    /** 认领/归还申请持久层 */
    private final ClaimMapper claimMapper;
    /** 物品持久层，用于校验物品存在性与状态 */
    private final ItemMapper itemMapper;
    /** 审核日志持久层 */
    private final AuditLogMapper auditLogMapper;
    /** 操作日志服务 */
    private final OperationLogService operationLogService;
    /** 用户持久层，用于查询操作人和发布人姓名、电话 */
    private final UserMapper userMapper;

    public ClaimServiceImpl(ClaimMapper claimMapper, ItemMapper itemMapper, AuditLogMapper auditLogMapper,
                            OperationLogService operationLogService, UserMapper userMapper) {
        this.claimMapper = claimMapper;
        this.itemMapper = itemMapper;
        this.auditLogMapper = auditLogMapper;
        this.operationLogService = operationLogService;
        this.userMapper = userMapper;
    }

    /**
     * 申请认领物品
     *
     * 认领是指失主在平台的拾物列表中找到了自己的失物，发起认领申请。
     * 校验规则：
     *   1. 不能认领自己发布的物品（自己不会"失"又"拾"同一个物品）
     *   2. 物品必须是已审核通过(status=1)的状态
     *   3. 同一用户对同一物品不能重复申请
     *
     * @param dto 认领申请信息（物品ID、描述、联系方式）
     * @return 入库后的申请实体
     * @throws IllegalArgumentException 物品不存在、状态不符、重复申请或认领自己物品时抛出
     */
    @Override
    public Claim applyClaim(ClaimApplyDTO dto) {
        // 不能认领自己的物品：发布者就是自己，说明逻辑矛盾
        var item = itemMapper.selectPublicById(dto.getItemId());
        if (item == null) throw new IllegalArgumentException("物品不存在");
        if (item.getUserId().equals(UserContext.getUserId()))
            throw new IllegalArgumentException("不能认领自己发布的物品");
        // 只有已审核通过(1)的物品才可被认领
        if (item.getStatus() != 1)
            throw new IllegalArgumentException("该物品当前不可认领");
        // 防止用户重复提交申请，污染审核队列
        if (claimMapper.countByItemAndUser(dto.getItemId(), UserContext.getUserId()) > 0)
            throw new IllegalArgumentException("您已申请过该物品");

        Claim claim = new Claim();
        claim.setItemId(dto.getItemId());
        claim.setUserId(UserContext.getUserId());
        claim.setType(0); // 0=认领
        claim.setDescription(dto.getDescription());
        claim.setContact(dto.getContact());
        claimMapper.insert(claim);
        return claim;
    }

    /**
     * 申请归还物品
     *
     * 归还是指拾主在平台上发现有人发布了自己捡到的物品的失物信息，
     * 拾主主动发起归还申请。
     * 申请时归还人需自行选择希望的交货方式（交换联系方式0 / 仓库转交1）。
     *
     * @param dto 归还申请信息（物品ID、归还描述、联系方式、交货方式选择）
     * @return 入库后的申请实体
     * @throws IllegalArgumentException 物品不存在、状态不符、重复申请或归还自己物品时抛出
     */
    @Override
    public Claim applyReturn(ReturnApplyDTO dto) {
        var item = itemMapper.selectPublicById(dto.getItemId());
        if (item == null) throw new IllegalArgumentException("物品不存在");
        if (item.getUserId().equals(UserContext.getUserId()))
            throw new IllegalArgumentException("不能归还自己发布的物品");
        if (item.getStatus() != 1)
            throw new IllegalArgumentException("该物品当前不可归还");
        if (claimMapper.countByItemAndUser(dto.getItemId(), UserContext.getUserId()) > 0)
            throw new IllegalArgumentException("您已申请过该物品");

        Claim claim = new Claim();
        claim.setItemId(dto.getItemId());
        claim.setUserId(UserContext.getUserId());
        claim.setType(1); // 1=归还
        claim.setDescription(dto.getDescription());
        claim.setContact(dto.getContact());
        // 归还人自行选择交货方式：0=交换联系方式, 1=仓库转交
        claim.setResolutionType(dto.getResolutionType());
        claimMapper.insert(claim);
        return claim;
    }

    /**
     * 获取待审核申请列表（管理员专用，分页）
     *
     * @param type     申请类型（0=认领, 1=归还, null=全部）
     * @param status   审核状态（0=待审核, 1=已通过, 2=已驳回, null=全部）
     * @param page     页码（从1开始）
     * @param pageSize 每页条数
     * @return 包含 list 和 total 的 Map
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public Map<String, Object> getAuditList(Integer type, Integer status, int page, int pageSize) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员可查看");
        int offset = (page - 1) * pageSize;
        List<Claim> list = claimMapper.selectAuditList(type, status, offset, pageSize);
        int total = claimMapper.countAuditList(type, status);
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 获取申请审核详情（管理员专用）
     *
     * @param id 申请主键 ID
     * @return 包含关联物品和用户信息的申请详情
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public Claim getAuditDetail(Long id) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员可查看");
        return claimMapper.selectAuditDetail(id);
    }

    /**
     * 审核认领/归还申请（管理员操作，事务性）
     *
     * 审核通过后根据申请类型决定交货方式：
     *   1. 认领(type=0)：使用发布人预设的 preferredResolution
     *   2. 归还(type=1)：使用归还人在申请时选择的 resolutionType
     * 审核通过时同步将物品状态更新为"已完成"(2)，
     * 同时写入审核日志和操作日志。
     *
     * @param id  申请主键 ID
     * @param dto 审核信息（通过/驳回、备注）
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    @Transactional // 审核操作涉及多表更新，需保证事务一致性
    public void audit(Long id, AuditDTO dto) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员可审核");
        boolean approved = dto.getApproved() != null && dto.getApproved();
        int claimStatus = approved ? 1 : 2; // 1=已通过, 2=已驳回
        Claim claim = claimMapper.selectById(id);

        // 交付方式：认领用发布人预设偏好，归还用归还人选择
        Integer resolution = null;
        if (approved && claim.getType() == 0) {
            // 认领场景：尊重发布人事先设定的偏好
            var pubItem = itemMapper.selectPublicById(claim.getItemId());
            resolution = (pubItem != null) ? pubItem.getPreferredResolution() : null;
        }
        claimMapper.audit(id, claimStatus, dto.getRemark(), UserContext.getUserId(), resolution);

        // 审核通过后，将对应物品状态更新为"已完成"(2)
        if (approved) {
            itemMapper.updateStatus(claim.getItemId(), 2); // 2=已完成
        }

        // 写入审核日志，用于追溯审核历史
        AuditLog log = new AuditLog();
        log.setItemId(claim.getItemId());
        log.setAuditorId(UserContext.getUserId());
        if (claim.getType() == 0) {
            log.setAction(approved ? 3 : 4); // 3=认领通过, 4=认领驳回
        } else {
            log.setAction(approved ? 5 : 6); // 5=归还通过, 6=归还驳回
        }
        log.setRemark(dto.getRemark());
        auditLogMapper.insert(log);

        // 写操作日志，记录管理员的审核行为
        var item = itemMapper.selectPublicById(claim.getItemId());
        var operator = userMapper.selectById(UserContext.getUserId());
        OperationLog oplog = new OperationLog();
        oplog.setOperatorId(UserContext.getUserId());
        oplog.setOperatorName(operator != null ? operator.getRealName() : "管理员");
        oplog.setOperationType(claim.getType() == 0 ? "认领审核" : "归还审核");
        oplog.setTargetType(item != null && item.getType() == 0 ? "失物" : "拾物");
        oplog.setItemId(claim.getItemId());
        oplog.setItemTitle(item != null ? item.getTitle() : "");
        oplog.setClaimId(claim.getId());
        oplog.setAction(approved ? "通过" : "驳回");
        oplog.setResolutionType(approved && dto.getResolutionType() != null
            ? (dto.getResolutionType() == 0 ? "交换联系方式" : "仓库转交") : null);
        oplog.setRemark(dto.getRemark());
        operationLogService.log(oplog);
    }

    /**
     * 批量获取物品的认领/归还申请（含联系电话替换逻辑）
     *
     * 核心业务规则——联系方式可见性：
     *   - 仓库转交(1)：双方都只能看到管理员电话，通过管理员居中协调
     *   - 交换联系方式(0)：认领/归还方可以看到发布人的真实电话
     *   - 仅审核通过(status=1)的申请才会暴露联系方式
     *
     * @param itemIds     物品 ID 列表
     * @param ownerUserId 物品所有者用户 ID（用于权限校验）
     * @return 申请列表（联系方式已按业务规则替换）
     * @throws IllegalArgumentException 查询他人物品的申请时抛出
     */
    @Override
    public List<Claim> getByItemIds(List<Long> itemIds, Long ownerUserId) {
        if (itemIds == null || itemIds.isEmpty()) return Collections.emptyList();
        // 验证所有权：所有用户（包括管理员）只能查看自己物品的申请
        for (Long itemId : itemIds) {
            var item = itemMapper.selectPublicById(itemId);
            if (item == null || !item.getUserId().equals(ownerUserId))
                throw new IllegalArgumentException("无权查看该物品的申请");
        }
        List<Claim> claims = claimMapper.selectByItemIds(itemIds);
        // 获取管理员电话作为仓库转交场景的默认联系方式
        User adminUser = userMapper.selectByUsername("admin");
        String adminPhone = (adminUser != null) ? adminUser.getPhone() : "13800000000";
        for (Claim c : claims) {
            if (c.getStatus() == 1) { // 仅审核通过的申请才暴露联系方式
                if (c.getResolutionType() != null && c.getResolutionType() == 1) {
                    // 仓库转交：双方都只能看到管理员电话，保护隐私
                    c.setContact(adminPhone);           // 拾取人看到的联系方式
                    c.setPublisherPhone(adminPhone);    // 认领人/归还人看到的联系方式
                } else if (c.getResolutionType() != null && c.getResolutionType() == 0) {
                    // 交换联系方式：展示发布人的真实电话
                    if (c.getType() == 0 || c.getType() == 1) {
                        var item = itemMapper.selectPublicById(c.getItemId());
                        if (item != null) {
                            var pub = userMapper.selectById(item.getUserId());
                            if (pub != null) c.setPublisherPhone(pub.getPhone());
                        }
                    }
                }
            }
        }
        return claims;
    }

    /**
     * 获取当前用户的申请列表（分页，含联系电话替换逻辑）
     *
     * 用户在"我的申请"页面查看自己的认领/归还申请记录。
     * 联系方式替换规则与 #getByItemIds(List, Long) 一致。
     *
     * @param type     申请类型（0=认领, 1=归还, null=全部）
     * @param page     页码（从1开始）
     * @param pageSize 每页条数
     * @return 包含 list 和 total 的 Map
     */
    @Override
    public Map<String, Object> getMyApplications(Integer type, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Claim> list = claimMapper.selectMyApplications(UserContext.getUserId(), type, offset, pageSize);
        // 同样替换联系方式：确保用户看到的电话遵循业务规则
        User adminUser = userMapper.selectByUsername("admin");
        String adminPhone = (adminUser != null) ? adminUser.getPhone() : "13800000000";
        for (Claim c : list) {
            if (c.getStatus() == 1) { // 仅审核通过后展示联系方式
                if (c.getResolutionType() != null && c.getResolutionType() == 1) {
                    // 仓库转交：展示管理员电话
                    c.setContact(adminPhone);
                    c.setPublisherPhone(adminPhone);
                } else if (c.getResolutionType() != null && c.getResolutionType() == 0) {
                    // 交换联系方式：展示发布人电话
                    var item = itemMapper.selectPublicById(c.getItemId());
                    if (item != null) {
                        var pub = userMapper.selectById(item.getUserId());
                        if (pub != null) c.setPublisherPhone(pub.getPhone());
                    }
                }
            }
        }
        int total = claimMapper.countMyApplications(UserContext.getUserId(), type);
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }
}
