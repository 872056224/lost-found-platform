package com.lostfound.mapper;

import com.lostfound.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 操作日志 Mapper —— 用户操作行为的记录与查询接口
 * 
 * 记录用户在系统中的关键操作（发布物品、申请认领、修改信息等），
 * 用于用户行为追踪、安全审计和数据统计。与 AuditLogMapper
 * 的区别在于，本 Mapper 面向全体用户操作，而非仅管理员审核动作。
 * 
 */
@Mapper
public interface OperationLogMapper {

    /**
     * 新增操作日志
     * 
     * 在用户执行关键操作时同步写入，记录操作人、操作类型、
     * 操作目标及相关上下文信息。
     * 
     *
     * @param log 待插入的操作日志实体
     * @return 受影响的行数
     */
    int insert(OperationLog log);

    /**
     * 查询全部操作日志（支持多条件筛选，分页）
     * 
     * 管理员后台使用，可按操作类型和时间范围过滤，
     * 结果按创建时间倒序排列。
     * 
     *
     * @param operationType 操作类型（null 则查全部类型）
     * @param startDate     起始日期（格式 yyyy-MM-dd，null 则不限）
     * @param endDate       截止日期（格式 yyyy-MM-dd，null 则不限）
     * @param offset        分页偏移量
     * @param limit         每页条数
     * @return 操作日志列表（按时间倒序）
     */
    List<OperationLog> selectAll(@Param("operationType") String operationType,
                                  @Param("startDate") String startDate,
                                  @Param("endDate") String endDate,
                                  @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 根据物品 ID 删除关联的操作日志
     * 
     * 删除物品时联动清理其相关的操作日志，
     * 保证数据一致性，避免产生悬空引用。
     * 
     *
     * @param itemId 物品 ID
     * @return 受影响的行数
     */
    int deleteByItemId(@Param("itemId") Long itemId);

    /**
     * 统计操作日志总数（支持筛选条件）
     *
     * @param operationType 操作类型（null 则统计全部）
     * @param startDate     起始日期（null 则不限）
     * @param endDate       截止日期（null 则不限）
     * @return 符合条件的总记录数
     */
    int countAll(@Param("operationType") String operationType,
                  @Param("startDate") String startDate,
                  @Param("endDate") String endDate);
}
