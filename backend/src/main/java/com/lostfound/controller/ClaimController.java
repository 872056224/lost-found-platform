package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.dto.ClaimApplyDTO;
import com.lostfound.dto.ReturnApplyDTO;
import com.lostfound.dto.AuditDTO;
import com.lostfound.security.UserContext;
import com.lostfound.service.ClaimService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 认领/归还控制器 —— 处理物品认领申请和归还申请的提交、审核、查询
 * 
 * 认领：用户声称自己是失主，申请取回物品。
 * 归还：拾到者将物品归还给失主或平台。
 * 两种申请流程均需管理员审核，以保证信息真实可靠。
 * 
 */
@RestController
@RequestMapping("/api")
public class ClaimController {

    /** 认领/归还业务服务 */
    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) { this.claimService = claimService; }

    /**
     * 提交认领申请
     * 
     * 申请人提供身份证明信息，说明认领理由，
     * 提交后进入待审核状态，等待管理员核实。
     * 
     * @param dto 认领申请信息（物品ID、申请人信息、证明材料等）
     * @return 提交结果
     */
    @PostMapping("/claims")
    public Result applyClaim(@Valid @RequestBody ClaimApplyDTO dto) {
        claimService.applyClaim(dto);
        return Result.ok("认领申请已提交，请等待管理员审核");
    }

    /**
     * 提交归还申请
     * 
     * 拾到者发起归还，说明归还方式（现场归还/邮寄等），
     * 管理员审核后协调失主与拾到者完成物品交接。
     * 
     * @param dto 归还申请信息（物品ID、归还方式、补充说明等）
     * @return 提交结果
     */
    @PostMapping("/returns")
    public Result applyReturn(@Valid @RequestBody ReturnApplyDTO dto) {
        claimService.applyReturn(dto);
        return Result.ok("归还申请已提交，请等待管理员审核");
    }

    /**
     * 管理员查询待审核的申请列表
     * 
     * 支持按申请类型（认领/归还）和状态筛选，
     * 分页返回以应对大量审核数据。
     * 
     * @param type 申请类型：1-认领，2-归还（可选）
     * @param status 审核状态（可选）
     * @param page 页码，默认1
     * @param pageSize 每页条数，默认12
     * @return 审核列表分页数据
     */
    @GetMapping("/applications/admin")
    public Result getAuditList(@RequestParam(required = false) Integer type,
                                @RequestParam(required = false) Integer status,
                                @RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "12") int pageSize) {
        return Result.ok(claimService.getAuditList(type, status, page, pageSize));
    }

    /**
     * 管理员查看申请详情
     * 
     * 包含申请人信息、物品信息、证明材料等完整数据，
     * 供管理员判断申请是否合理。
     * 
     * @param id 申请ID
     * @return 申请完整详情
     */
    @GetMapping("/applications/admin/{id}")
    public Result getAuditDetail(@PathVariable Long id) {
        return Result.ok(claimService.getAuditDetail(id));
    }

    /**
     * 管理员审核申请（通过或驳回）
     * 
     * 审核结果会通知申请人。通过后进入后续交接流程，
     * 驳回时附带原因说明，方便申请人了解情况。
     * 
     * @param id 申请ID
     * @param dto 审核信息（是否通过、审核备注）
     * @return 审核结果
     */
    @PutMapping("/applications/{id}/audit")
    public Result audit(@PathVariable Long id, @RequestBody AuditDTO dto) {
        claimService.audit(id, dto);
        return Result.ok(dto.getApproved() ? "审核通过" : "已驳回");
    }

    /**
     * 查询当前用户的申请记录
     * 
     * 用户可查看自己提交的所有认领/归还申请及其审核状态，
     * 当前用户身份从JWT上下文中获取，避免越权。
     * 
     * @param type 申请类型筛选（可选）
     * @param page 页码，默认1
     * @param pageSize 每页条数，默认12
     * @return 当前用户申请的分页列表
     */
    @GetMapping("/applications/my")
    public Result getMyApplications(@RequestParam(required = false) Integer type,
                                     @RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "12") int pageSize) {
        return Result.ok(claimService.getMyApplications(type, page, pageSize));
    }

    /**
     * 根据物品ID批量查询关联的申请记录
     * 
     * 用于物品发布者查看自己物品收到的认领/归还申请。
     * 内部校验当前用户只能查看自己物品的申请，防止越权。
     * 
     * @param itemIds 物品ID列表，逗号分隔，如 "1,2,3"
     * @return 这些物品关联的申请记录列表
     */
    @GetMapping("/applications/by-items")
    public Result getByItemIds(@RequestParam String itemIds) {
        // 将逗号分隔的字符串解析为Long列表
        List<Long> ids = Arrays.stream(itemIds.split(","))
            .map(Long::parseLong).collect(Collectors.toList());
        // 只能看自己物品的申请，通过UserContext获取当前用户ID进行权限校验
        return Result.ok(claimService.getByItemIds(ids, UserContext.getUserId()));
    }
}
