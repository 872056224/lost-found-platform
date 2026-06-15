package com.lostfound.service;

import com.lostfound.entity.OperationLog;
import java.util.Map;

/**
 * 操作日志服务接口 —— 定义操作日志的记录和查询操作
 *
 * 操作日志用于追踪管理员的关键操作（审核、下架、删除等），
 * 便于事后审计和问题排查。
 */
public interface OperationLogService {

    /**
     * 记录一条操作日志
     *
     * 在各业务操作（审核、下架、删除等）完成后调用，异步记录操作人、操作类型、操作对象等信息。
     *
     * @param log 操作日志实体（包含操作人、操作类型、目标、动作等字段）
     */
    void log(OperationLog log);

    /**
     * 分页查询操作日志（支持按操作类型、日期范围筛选）
     * @param operationType 操作类型（如"物品审核"、"认领审核"、"归还审核"）
     * @param startDate 开始日期（yyyy-MM-dd）
     * @param endDate 结束日期（yyyy-MM-dd）
     * @param page 页码（从1开始）
     * @param pageSize 每页条数
     * @return {list: 日志列表, total: 总记录数}
     */
    Map<String,Object> getAll(String operationType, String startDate, String endDate, int page, int pageSize);
}
