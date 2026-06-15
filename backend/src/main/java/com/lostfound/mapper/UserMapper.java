package com.lostfound.mapper;

import com.lostfound.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户 Mapper —— 用户账号的 CRUD 操作接口
 * 
 * 负责与用户表的数据库交互，包括根据用户名/ID查询用户、
 * 新增用户以及更新用户信息。MyBatis 在运行时自动生成
 * 该接口的代理实现，SQL 语句定义在对应的 XML 映射文件中。
 * 
 */
@Mapper
public interface UserMapper {

    /**
     * 根据用户名查询用户
     * 
     * 用于登录验证、注册重名检查等场景。用户名在数据库中为唯一索引，
     * 因此最多返回一条记录。
     * 
     *
     * @param username 登录用户名（唯一）
     * @return 匹配的 User 实体，未找到时返回 null
     */
    User selectByUsername(@Param("username") String username);

    /**
     * 根据主键 ID 查询用户
     *
     * @param id 用户主键 ID
     * @return 匹配的 User 实体，未找到时返回 null
     */
    User selectById(@Param("id") Long id);

    /**
     * 新增用户（注册）
     * 
     * 插入新用户记录，密码在 Service 层已通过 BCrypt 加密后再入库。
     * 
     *
     * @param user 待插入的用户实体
     * @return 受影响的行数（成功为 1）
     */
    int insert(User user);

    /**
     * 根据主键 ID 更新用户信息
     * 
     * 动态更新：仅更新传入实体中不为 null 的字段，
     * null 字段保持数据库原值不变。
     * 
     *
     * @param user 包含待更新字段的用户实体（id 字段必填）
     * @return 受影响的行数
     */
    int updateById(User user);
}
