package com.lostfound.service.impl;

import com.lostfound.entity.OperationLog;
import com.lostfound.mapper.OperationLogMapper;
import com.lostfound.service.OperationLogService;
import org.springframework.stereotype.Service;
import java.util.*;

/**
 * 操作日志服务实现 —— 记录和查询管理员操作日志
 *
 * 操作日志是系统审计的核心组件，记录所有管理操作（物品审核、认领审核、归还审核等）。
 * 日志仅可追加写入，不可修改或删除，确保审计链的完整性。
 * 提供按操作类型和时间范围的分页查询，用于管理后台的审计追踪。
 */
@Service
public class OperationLogServiceImpl implements OperationLogService {

    /** 操作日志持久层 */
    private final OperationLogMapper mapper;

    public OperationLogServiceImpl(OperationLogMapper m) { this.mapper = m; }

    /**
     * 写入一条操作日志
     *
     * 日志由各业务方法（物品审核、申请审核等）构造好实体后统一调用此方法入库。
     * 操作为纯追加，不提供修改和删除能力，保障审计不可篡改。
     *
     * @param log 操作日志实体，包含操作人、操作类型、目标、动作、备注等
     */
    @Override
    public void log(OperationLog log) {
        mapper.insert(log);
    }

    /**
     * 分页查询操作日志
     *
     * 支持按操作类型和时间范围进行筛选，用于管理后台的审计日志查看。
     * 查询参数均为可选，未传递时不做过滤。
     *
     * @param operationType 操作类型（"物品审核"、"认领审核"、"归还审核"等），null 表示全部
     * @param startDate     开始日期（yyyy-MM-dd），null 表示不限开始时间
     * @param endDate       结束日期（yyyy-MM-dd），null 表示不限结束时间
     * @param page          页码（从1开始）
     * @param pageSize      每页条数
     * @return 包含 list（日志列表）和 total（总数）的 Map
     */
    @Override
    public Map<String, Object> getAll(String operationType, String startDate, String endDate, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<OperationLog> list = mapper.selectAll(operationType, startDate, endDate, offset, pageSize);
        int total = mapper.countAll(operationType, startDate, endDate);
        Map<String, Object> r = new HashMap<>();
        r.put("list", list);
        r.put("total", total);
        return r;
    }
}
