package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.service.OperationLogService;
import org.springframework.web.bind.annotation.*;

/**
 * 操作日志控制器 —— 查询系统操作日志
 * 
 * 操作日志记录管理员和用户的关键操作（审核、删除、发布等），
 * 用于安全审计、问题追溯和行为分析。
 * 仅管理员可查询，支持按操作类型和时间范围筛选。
 * 
 */
@RestController
@RequestMapping("/api/operation-logs")
public class OperationLogController {

    /** 操作日志业务服务 */
    private final OperationLogService service;

    public OperationLogController(OperationLogService s) { this.service = s; }

    /**
     * 查询操作日志列表（管理员操作）
     * 
     * 支持多条件组合筛选和分页，用于管理后台的审计日志查看。
     * 按时间倒序排列，最近的操作记录优先展示。
     * 
     * @param operationType 操作类型筛选（如 "AUDIT"、"DELETE"、"PUBLISH"），可选
     * @param startDate 开始日期（格式如 "2026-01-01"），可选
     * @param endDate 结束日期（格式如 "2026-06-15"），可选
     * @param page 页码，默认1
     * @param pageSize 每页条数，默认15
     * @return 操作日志分页数据（包含总条数、日志列表）
     */
    @GetMapping
    public Result getAll(@RequestParam(required=false) String operationType,
                         @RequestParam(required=false) String startDate,
                         @RequestParam(required=false) String endDate,
                         @RequestParam(defaultValue="1") int page,
                         @RequestParam(defaultValue="15") int pageSize) {
        return Result.ok(service.getAll(operationType, startDate, endDate, page, pageSize));
    }
}
