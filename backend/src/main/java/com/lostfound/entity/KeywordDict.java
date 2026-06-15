package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 关键词字典实体 —— 用于物品搜索的关键词推荐和维护
 * 
 * 系统根据历史物品标题和关键词统计高频词汇，存入该表作为搜索建议词。
 * freq 字段记录词频，用于排序——高频词优先展示在搜索建议中，
 * 帮助用户更快地找到匹配的失物/拾物记录。
 * 每个关键词可关联到特定分类，实现分类维度下的关键词推荐。
 * 
 */
@Data
public class KeywordDict {

    /** 字典词条主键 */
    private Long id;

    /** 关键词文本 */
    private String word;

    /** 关联的分类ID（可为空，表示全局关键词） */
    private Integer categoryId;

    /**
     * 词频 —— 该关键词在历史数据中出现的次数，
     * 用于搜索建议排序（频率高的词排在前面）
     */
    private Integer freq;

    /**
     * 最近一次词频更新时间 —— 用于判断该词条是否已过时，
     * 过期未被更新的冷门词可选择清理
     */
    private LocalDateTime updateTime;
}
