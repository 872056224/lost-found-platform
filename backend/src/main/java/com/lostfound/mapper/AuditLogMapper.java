package com.lostfound.mapper;

import com.lostfound.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 审核日志 Mapper —— 审核操作的审计追踪接口
 * 
 * 记录管理员对物品和认领申请的所有审核操作，
 * 包括通过、驳回、下架等动作。每一条日志关联具体物品
 * 和审核人，用于事后追溯和责任界定。
 * 
 * 
 * action 字段含义：
 * 
 *   - 0 —— 通过发布
 *   - 1 —— 驳回发布
 *   - 2 —— 下架
 *   - 3 —— 通过认领
 *   - 4 —— 驳回认领
 *   - 5 —— 通过归还
 *   - 6 —— 驳回归还
 * 
 * 
 */
@Mapper
public interface AuditLogMapper {

    /**
     * 新增审核日志
     * 
     * 每次管理员执行审核操作时同步写入日志，
     * 确保所有审核行为可追溯。
     * 
     *
     * @param log 待插入的审核日志实体
     * @return 受影响的行数
     */
    int insert(AuditLog log);

    /**
     * 根据物品 ID 查询关联的审核日志
     * 
     * 返回该物品从发布到完结的全部审核历史，
     * 按时间倒序排列，最新操作在前。
     * 
     *
     * @param itemId 物品 ID
     * @return 审核日志列表
     */
    List<AuditLog> selectByItemId(@Param("itemId") Long itemId);

    /**
     * 查询全部审核日志（分页）
     * 
     * 供管理员审计后台查看所有审核操作记录。
     * 
     *
     * @param offset 分页偏移量
     * @param limit  每页条数
     * @return 审核日志列表（按时间倒序）
     */
    List<AuditLog> selectAll(@Param("offset") int offset, @Param("limit") int limit);

    /**
     * 根据物品 ID 删除关联的审核日志
     * 
     * 删除物品时联动清理其审核日志，保持数据一致性。
     * 
     *
     * @param itemId 物品 ID
     * @return 受影响的行数
     */
    int deleteByItemId(@Param("itemId") Long itemId);

    /**
     * 统计审核日志总数
     *
     * @return 审核日志总记录数
     */
    int countAll();
}
