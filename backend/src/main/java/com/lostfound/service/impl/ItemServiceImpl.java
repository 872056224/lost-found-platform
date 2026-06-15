package com.lostfound.service.impl;

import com.lostfound.dto.ItemPublishDTO;
import com.lostfound.dto.ItemQueryDTO;
import com.lostfound.entity.Item;
import com.lostfound.entity.OperationLog;
import com.lostfound.mapper.ItemMapper;
import com.lostfound.mapper.KeywordDictMapper;
import com.lostfound.mapper.ClaimMapper;
import com.lostfound.mapper.AuditLogMapper;
import com.lostfound.mapper.OperationLogMapper;
import com.lostfound.mapper.UserMapper;
import com.lostfound.security.UserContext;
import com.lostfound.service.ItemService;
import com.lostfound.service.OperationLogService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 物品服务实现 —— 失物/拾物物品的发布、查询、审核、下架、去重等核心业务逻辑
 *
 * 物品是系统的核心领域对象，分为失物(0)和拾物(1)两种类型。
 * 物品发布后需经管理员审核方可公开展示；审核通过后进入30天公示期，到期自动下架。
 * 本服务还负责关键词提取与去重检测，帮助用户快速匹配相似物品。
 */
@Service
public class ItemServiceImpl implements ItemService {

    /** 物品数据持久层 */
    private final ItemMapper itemMapper;
    /** 关键词字典，用于累计关键词与分类的映射关系 */
    private final KeywordDictMapper keywordDictMapper;
    /** OSS 对象存储服务，用于生成图片签名 URL */
    private final com.lostfound.service.OssService ossService;
    /** 操作日志服务，记录审核、下架等管理行为 */
    private final OperationLogService operationLogService;
    /** 用户数据持久层，用于查询操作人姓名 */
    private final UserMapper userMapper;
    /** 认领/归还申请持久层，用于级联删除 */
    private final ClaimMapper claimMapper;
    /** 审核日志持久层，用于级联删除 */
    private final AuditLogMapper auditLogMapper;
    /** 操作日志持久层，用于级联删除 */
    private final OperationLogMapper operationLogMapper;

    public ItemServiceImpl(ItemMapper itemMapper, KeywordDictMapper keywordDictMapper,
                           com.lostfound.service.OssService ossService,
                           OperationLogService operationLogService, UserMapper userMapper,
                           ClaimMapper claimMapper, AuditLogMapper auditLogMapper,
                           OperationLogMapper operationLogMapper) {
        this.itemMapper = itemMapper;
        this.keywordDictMapper = keywordDictMapper;
        this.ossService = ossService;
        this.operationLogService = operationLogService;
        this.userMapper = userMapper;
        this.claimMapper = claimMapper;
        this.auditLogMapper = auditLogMapper;
        this.operationLogMapper = operationLogMapper;
    }

    /**
     * 发布物品
     *
     * 拾物(type=1)必须上传总览图和至少1张细节图，以此保证拾物信息的可信度；
     * 失物(type=0)不做强制要求。物品发布后默认进入待审核状态(0)，有效期30天。
     * 同时从标题提取关键词并维护关键词字典，用于后续去重检测。
     *
     * @param dto 发布信息（分类、类型、标题、描述、位置、图片等）
     * @return 入库后的物品实体
     * @throws IllegalArgumentException 拾物未传图片时抛出
     */
    @Override
    public Item publish(ItemPublishDTO dto) {
        // 拾物必须上传图片，提升信息可信度，防止恶意发布
        if (dto.getType() == 1) {
            if (dto.getOverviewImage() == null || dto.getOverviewImage().isEmpty())
                throw new IllegalArgumentException("拾物必须上传总览图");
            if (dto.getDetailImages() == null || dto.getDetailImages().isEmpty())
                throw new IllegalArgumentException("拾物必须上传至少1张细节图");
        }

        Item item = new Item();
        item.setUserId(UserContext.getUserId());
        item.setCategoryId(dto.getCategoryId());
        item.setType(dto.getType());             // 0=失物, 1=拾物
        item.setTitle(dto.getTitle());
        item.setDescription(dto.getDescription());
        item.setLocation(dto.getLocation());
        item.setItemDate(dto.getItemDate());
        item.setOverviewImage(dto.getOverviewImage());
        item.setDetailImages(dto.getDetailImages());
        item.setSecretLocation(dto.getSecretLocation());
        item.setSecretTime(LocalDateTime.parse(dto.getSecretTime()));
        item.setSecretDetail(dto.getSecretDetail());
        item.setPreferredResolution(dto.getPreferredResolution());
        // 默认30天有效期，防止信息长期滞留
        item.setExpireTime(LocalDateTime.now().plusDays(30));

        // 提取关键词：基于2-gram分词，用于后续去重和模糊搜索
        String keywords = extractKeywords(dto.getTitle());
        item.setKeywords(keywords);

        itemMapper.insert(item);

        // 更新关键词库：累计每个关键词出现的分类，辅助后续智能匹配
        if (keywords != null) {
            for (String kw : keywords.split(",")) {
                if (!kw.trim().isEmpty()) {
                    keywordDictMapper.insertOrUpdate(kw.trim(), dto.getCategoryId());
                }
            }
        }
        return item;
    }

    /**
     * 获取公开物品列表（分页）
     *
     * 根据用户角色控制可见范围：
     * 管理员可查看全部状态（包括待审核0和已驳回3）；
     * 普通用户默认排除待审核(0)、已驳回(3)、已过期(4)的物品。
     *
     * @param query 查询条件（类型、分类、状态、关键词、日期范围、分页参数）
     * @return 包含 list（物品列表）和 total（总数）的 Map
     */
    @Override
    public Map<String, Object> getPublicList(ItemQueryDTO query) {
        // 非管理员默认看不到待审核(0)和已驳回(3)的物品
        List<Integer> excludeStatuses = new ArrayList<>();
        if (query.getIncludeAll() != null && query.getIncludeAll()) {
            // 管理员仓库：展示全部状态
        }
        else if (!UserContext.isAdmin()) {
            if (query.getStatus() == null) {
                excludeStatuses.add(0); // 待审核
                excludeStatuses.add(3); // 已驳回
            }
            // 非管理员也看不到已过期(4)的物品，只看有效和已完成的
            if (query.getStatus() == null) excludeStatuses.add(4);
        }
        int offset = (query.getPage() - 1) * query.getPageSize();
        List<Item> list = itemMapper.selectPublicList(query.getType(), query.getCategoryId(),
                query.getStatus(), query.getKeyword(), query.getStartDate(), query.getEndDate(),
                excludeStatuses.isEmpty() ? null : excludeStatuses,
                offset, query.getPageSize());
        int total = itemMapper.countPublicList(query.getType(), query.getCategoryId(),
                query.getStatus(), query.getKeyword(), query.getStartDate(), query.getEndDate(),
                excludeStatuses.isEmpty() ? null : excludeStatuses);
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 获取物品公开详情
     *
     * 返回的物品信息不包含隐藏字段（如 secretLocation、secretTime 等），
     * 隐藏信息需通过 #getSecretInfo(Long) 单独获取。
     *
     * @param id 物品主键 ID
     * @return 物品实体，不存在返回 null
     */
    @Override
    public Item getPublicDetail(Long id) {
        return itemMapper.selectPublicById(id);
    }

    /**
     * 获取物品隐藏信息（保密地点、时间、详情等）
     *
     * 仅物品发布者本人和管理员可以查看隐藏信息，
     * 用于保护用户隐私且确保管理员可以审核真实信息。
     *
     * @param id 物品主键 ID
     * @return 包含隐藏字段的物品实体
     * @throws IllegalArgumentException 非发布者且非管理员访问时抛出
     */
    @Override
    public Item getSecretInfo(Long id) {
        Item item = itemMapper.selectSecretById(id);
        // 权限校验：只有发布者本人和管理员才能查看隐藏信息
        if (item == null) return null;
        Long userId = UserContext.getUserId();
        if (!UserContext.isAdmin() && !item.getUserId().equals(userId))
            throw new IllegalArgumentException("无权查看隐藏信息");
        return item;
    }

    /**
     * 获取当前用户发布的物品列表（分页）
     *
     * 用户在"我的物品"页面查看自己发布的失物和拾物。
     *
     * @param type     物品类型（0=失物, 1=拾物, null=全部）
     * @param status   物品状态（null=全部）
     * @param page     页码（从1开始）
     * @param pageSize 每页条数
     * @return 包含 list 和 total 的 Map
     */
    @Override
    public Map<String, Object> getMyList(Integer type, Integer status, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Item> list = itemMapper.selectMyList(UserContext.getUserId(), type, status, offset, pageSize);
        int total = itemMapper.countMyList(UserContext.getUserId(), type, status);
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 物品审核（管理员操作）
     *
     * 审核通过(status=1)后物品进入公开展示列表，同时重置30天有效期；
     * 审核驳回(status=3)后物品仅发布者可见。
     * 审核操作会记录操作日志，用于审计追溯。
     *
     * @param id       物品主键 ID
     * @param approved true=通过, false=驳回
     * @param remark   审核备注（驳回原因等）
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public void audit(Long id, boolean approved, String remark) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员");
        int newStatus = approved ? 1 : 3; // 1=已通过, 3=已驳回
        itemMapper.updateStatus(id, newStatus);
        // 审核通过后重置30天有效期，从当前时间重新计算
        if (approved) {
            itemMapper.updateExpireTime(id, LocalDateTime.now().plusDays(30).toString());
        }
        // 记录操作日志，便于审计追溯
        Item item = itemMapper.selectPublicById(id);
        var operator = userMapper.selectById(UserContext.getUserId());
        OperationLog oplog = new OperationLog();
        oplog.setOperatorId(UserContext.getUserId());
        oplog.setOperatorName(operator != null ? operator.getRealName() : "管理员");
        oplog.setOperationType("物品审核");
        oplog.setTargetType(item != null && item.getType() == 0 ? "失物" : "拾物");
        oplog.setItemId(id);
        oplog.setItemTitle(item != null ? item.getTitle() : "");
        oplog.setAction(approved ? "通过" : "驳回");
        oplog.setRemark(remark);
        operationLogService.log(oplog);
    }

    /**
     * 物品下架（管理员操作）
     *
     * 将物品状态设为已过期(4)，使其在公开列表中不可见。
     * 不同于物理删除，下架后数据仍保留。
     *
     * @param id 物品主键 ID
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public void offline(Long id) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员可下架");
        itemMapper.updateStatus(id, 4); // 4=已过期/下架
    }

    /**
     * 重复物品检测
     *
     * 基于 Jaccard 相似度算法，将新物品标题的关键词与同分类下已有物品的关键词进行比对。
     * 相似度 >= 0.6 视为疑似重复，提醒发布者避免重复提交。
     *
     * @param categoryId 物品分类 ID
     * @param title      物品标题
     * @param excludeId  排除的物品 ID（排除自身，在编辑场景下使用）
     * @return 疑似重复的物品列表，每个元素包含 id、title、keywords 等字段
     */
    @Override
    public List<Map<String, Object>> checkDuplicate(Long categoryId, String title, Long excludeId) {
        // 查询同分类下所有物品的关键词
        List<Map<String, Object>> items = itemMapper.selectKeywordsByCategory(categoryId.intValue(), excludeId);
        String[] inputKws = extractKeywords(title).split(",");
        Set<String> inputSet = new HashSet<>(Arrays.asList(inputKws));

        List<Map<String, Object>> duplicates = new ArrayList<>();
        for (Map<String, Object> item : items) {
            String kwStr = (String) item.get("keywords");
            if (kwStr == null || kwStr.isEmpty()) continue;
            Set<String> itemSet = new HashSet<>(Arrays.asList(kwStr.split(",")));
            // Jaccard相似度 = |A ∩ B| / |A ∪ B|，衡量两个关键词集合的重叠程度
            Set<String> intersection = new HashSet<>(inputSet);
            intersection.retainAll(itemSet);
            Set<String> union = new HashSet<>(inputSet);
            union.addAll(itemSet);
            double similarity = union.isEmpty() ? 0 : (double) intersection.size() / union.size();
            // 相似度阈值 0.6：兼顾误报率和漏报率的经验值
            if (similarity >= 0.6) {
                duplicates.add(item);
            }
        }
        return duplicates;
    }

    /**
     * 批量过期处理（定时任务）
     *
     * 每天凌晨2点执行，将超过有效期且未完成的物品批量标记为过期(4)。
     * 使用 @Scheduled 注解实现，由 Spring 调度器驱动。
     */
    @Override
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2:00执行
    public void batchExpire() {
        itemMapper.batchExpire();
    }

    /**
     * 获取物品状态统计
     *
     * 按状态分组统计物品数量，用于管理后台仪表盘展示。
     *
     * @return 统计列表，每个 Map 包含 status 和 count 两个字段
     */
    @Override
    public List<Map<String, Object>> getStats() {
        return itemMapper.countByStatus();
    }

    /**
     * 获取物品细节图的 OSS 签名 URL 列表
     *
     * 细节图存储在 OSS 私有 Bucket 中，需要通过签名 URL 才能临时访问。
     * 仅管理员可调用此方法，防止图片链接被非授权泄露。
     *
     * @param id 物品主键 ID
     * @return 签名后的细节图 URL 列表
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public List<String> getDetailImageUrls(Long id) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员可查看细节图");
        Item item = itemMapper.selectSecretById(id);
        if (item == null || item.getDetailImages() == null || item.getDetailImages().isEmpty())
            return Collections.emptyList();
        List<String> raw = parseJsonArray(item.getDetailImages());
        // 将原始 URL 转换为 OSS 签名 URL，提供临时访问权限（默认30分钟有效）
        List<String> signed = new ArrayList<>();
        for (String url : raw) {
            try {
                String path = extractOssPath(url);
                if (path != null) signed.add(ossService.generateAccessUrl(path));
                else signed.add(url);
            } catch (Exception e) { signed.add(url); } // 签名失败时回退为原始 URL
        }
        return signed;
    }

    /**
     * 删除物品（管理员操作，级联删除关联数据）
     *
     * @param id 物品主键 ID
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public void deleteItem(Long id) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员");
        // 先删除关联的认领/审核/操作日志，再删物品本身，保证数据一致性
        deleteRelated(id);
        itemMapper.deleteById(id);
    }

    /**
     * 批量删除物品（管理员操作，级联删除关联数据）
     *
     * @param ids 物品主键 ID 列表
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public void batchDelete(List<Long> ids) {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员");
        if (ids != null && !ids.isEmpty()) {
            // 逐条级联删除关联数据，保证每条物品的关联都被清理
            for (Long id : ids) {
                deleteRelated(id);
            }
            itemMapper.batchDelete(ids);
        }
    }

    /**
     * 删除所有已过期物品（管理员操作）
     *
     * @return 成功返回 0
     * @throws IllegalArgumentException 非管理员调用时抛出
     */
    @Override
    public int deleteExpired() {
        if (!UserContext.isAdmin()) throw new IllegalArgumentException("仅管理员");
        itemMapper.deleteExpired();
        return 0;
    }

    /**
     * 级联删除物品的关联数据
     *
     * 删除物品时需同步删除其认领/归还申请、审核日志、操作日志，
     * 防止残留孤儿数据导致业务异常。
     *
     * @param itemId 物品主键 ID
     */
    private void deleteRelated(Long itemId) {
        // 删除关联的认领/归还申请、审核日志、操作日志
        claimMapper.deleteByItemId(itemId);
        auditLogMapper.deleteByItemId(itemId);
        operationLogMapper.deleteByItemId(itemId);
    }

    /**
     * 从 OSS 完整 URL 中提取相对路径
     *
     * 例如从 https://bucket.oss-cn-hangzhou.aliyuncs.com/items/20240615/overview/xxx.jpg
     * 提取出 items/20240615/overview/xxx.jpg，用于调用 OSS API。
     *
     * @param url 完整的 OSS URL
     * @return OSS 相对路径，无法解析时返回 null
     */
    private String extractOssPath(String url) {
        if (url == null) return null;
        // 截取 ".com/" 之后的部分作为 OSS objectKey
        int idx = url.indexOf(".com/");
        return idx > 0 ? url.substring(idx + 4) : null;
    }

    /**
     * 简易2-gram中文分词提取关键词
     *
     * 对输入文本按每2个连续字符进行切分，去重后以逗号拼接。
     * 这是轻量级的中文关键词提取方案，适合标题级别的短文本。
     *
     * @param text 输入文本
     * @return 逗号分隔的关键词字符串，文本长度不足2时原样返回
     */
    private String extractKeywords(String text) {
        if (text == null || text.length() < 2) return text;
        // 使用 LinkedHashSet 去重的同时保持顺序
        Set<String> words = new LinkedHashSet<>();
        for (int i = 0; i < text.length() - 1; i++) {
            words.add(text.substring(i, i + 2));
        }
        return String.join(",", words);
    }

    /**
     * 简易JSON数组解析
     *
     * 将形如 ["url1","url2"] 的 JSON 字符串解析为 Java List。
     * 不做严格的 JSON 校验，仅处理标准的字符串数组格式。
     *
     * @param json JSON 格式的字符串数组
     * @return 解析后的 URL 字符串列表
     */
    private List<String> parseJsonArray(String json) {
        List<String> result = new ArrayList<>();
        json = json.trim();
        if (json.startsWith("[") && json.endsWith("]")) {
            json = json.substring(1, json.length() - 1);
            for (String part : json.split(",")) {
                // 去除首尾引号和空白字符
                part = part.trim().replaceAll("^\"|\"$", "");
                if (!part.isEmpty()) result.add(part);
            }
        }
        return result;
    }
}
