package com.lostfound;

import com.lostfound.entity.Category;
import com.lostfound.entity.User;
import com.lostfound.mapper.CategoryMapper;
import com.lostfound.mapper.UserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 应用启动数据初始化器 —— 在 Spring 容器启动完成后执行一次性的基础数据初始化。
 * 
 * 职责：
 * <ol>
 *   - 创建默认管理员账号（如果不存在），方便首次部署后直接登录。
 *   - 初始化物品分类列表（如果分类表为空），确保业务模块有可用的基础分类数据。
 * </ol>
 * 
 * 
 * 实现 CommandLineRunner 接口，由 Spring Boot 自动在应用启动后回调 #run(String...)。
 * 幂等设计：每次启动都会检查数据是否已存在，避免重复插入。
 * 
 */
@Component
public class DataInitializer implements CommandLineRunner {

    /** 用于查询和插入用户数据的 MyBatis 映射接口 */
    private final UserMapper userMapper;

    /** 用于查询和插入分类数据的 MyBatis 映射接口 */
    private final CategoryMapper categoryMapper;

    /**
     * BCrypt 密码编码器 —— 管理员密码存储时必须加密，不可明文入库。
     * 直接在字段上初始化（不走 Spring 容器注入），避免循环依赖。
     */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 构造器注入 Mapper 依赖。
     *
     * @param userMapper     用户表数据访问接口
     * @param categoryMapper 分类表数据访问接口
     */
    public DataInitializer(UserMapper userMapper, CategoryMapper categoryMapper) {
        this.userMapper = userMapper;
        this.categoryMapper = categoryMapper;
    }

    /**
     * 应用启动回调 —— 执行初始化逻辑。
     * 
     * 初始化前会检查数据是否已存在（幂等保证），
     * 并通过控制台打印结果日志，方便运维排查。
     * 
     *
     * @param args 命令行传入的原始参数（此方法不使用）
     */
    @Override
    public void run(String... args) {
        // ---- 初始化管理员账号 ----
        // 检查 admin 用户是否已存在，避免重复执行时抛出唯一约束冲突
        if (userMapper.selectByUsername("admin") == null) {
            User admin = new User();
            admin.setUsername("admin");
            // 密码必须 BCrypt 加密后存储，Spring Security 认证时才能正确比对
            admin.setPassword(encoder.encode("admin123"));
            admin.setRealName("管理员");
            admin.setPhone("13800000000");
            admin.setRole(1);   // role=1 表示管理员角色（0=普通用户）
            admin.setStatus(0); // status=0 表示正常状态（1=禁用）
            userMapper.insert(admin);
            System.out.println(">>> 管理员账号已创建: admin/admin123");
        }

        // ---- 初始化物品分类 ----
        // 分类表为空时才插入默认分类，保证幂等性和数据一致性
        if (categoryMapper.count() == 0) {
            // 按业务场景预设 6 个常用分类，sortOrder 决定前端展示顺序
            String[] names = {"证件卡片", "电子数码", "生活用品", "服饰配件", "书籍文具", "其他物品"};
            for (int i = 0; i < names.length; i++) {
                Category c = new Category();
                c.setName(names[i]);
                c.setSortOrder(i + 1); // 从 1 开始的排序序号
                categoryMapper.insert(c);
            }
            System.out.println(">>> 物品分类已初始化");
        }
    }
}
