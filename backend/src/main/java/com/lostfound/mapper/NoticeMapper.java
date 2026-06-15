package com.lostfound.mapper;

import com.lostfound.entity.Notice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 公告 Mapper —— 系统公告的数据访问接口
 * 
 * 负责公告的增删改查。公告由管理员发布，用于向所有用户
 * 展示系统通知、使用规则、注意事项等。公告支持置顶（isTop）
 * 和草稿/发布（status）两种状态控制。
 * 
 */
@Mapper
public interface NoticeMapper {

    /**
     * 查询已发布的公告（按置顶优先+时间倒序，限定条数）
     * 
     * 仅返回 status=1（已发布）状态的公告，isTop=1（置顶）的排在前面，
     * 其余按 createTime 倒序。limit 参数控制返回条数，用于首页公告栏展示。
     * 
     *
     * @param limit 最大返回条数
     * @return 已发布的公告列表（置顶优先）
     */
    List<Notice> selectPublished(@Param("limit") int limit);

    /**
     * 查询全部公告（含草稿和已发布）
     * 
     * 管理员后台使用，按 createTime 倒序返回所有公告，
     * 用于公告管理列表的展示。
     * 
     *
     * @return 全部公告列表
     */
    List<Notice> selectAll();

    /**
     * 根据主键 ID 查询单个公告
     *
     * @param id 公告 ID
     * @return 匹配的 Notice 实体，未找到时返回 null
     */
    Notice selectById(@Param("id") Long id);

    /**
     * 新增公告
     * 
     * 新公告默认 isTop=0（非置顶），status 由前端传入
     * （0:草稿, 1:发布）。
     * 
     *
     * @param notice 待插入的公告实体
     * @return 受影响的行数
     */
    int insert(Notice notice);

    /**
     * 根据主键 ID 更新公告
     *
     * @param notice 包含待更新字段的公告实体（id 字段必填）
     * @return 受影响的行数
     */
    int updateById(Notice notice);

    /**
     * 根据主键 ID 删除公告
     *
     * @param id 公告 ID
     * @return 受影响的行数
     */
    int deleteById(@Param("id") Long id);
}
