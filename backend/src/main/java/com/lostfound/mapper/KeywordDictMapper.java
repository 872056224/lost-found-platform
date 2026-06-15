package com.lostfound.mapper;

import com.lostfound.entity.KeywordDict;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 关键词词典 Mapper —— 关键词统计与管理接口
 * 
 * 维护一个按分类汇聚的关键词词典。每当用户发布物品时，
 * 系统将该物品的关键词拆分后写入词典，供判重和搜索热词推荐使用。
 * 使用 INSERT ... ON DUPLICATE KEY UPDATE 策略：
 * 同一分类下同一关键词若已存在，则递增其频次（freq）；
 * 若不存在，则新增记录。
 * 
 * 
 * 频次（freq）反映了该关键词在某分类下被使用的热度，
 * 可用于：
 * 
 *   - 搜索建议：优先推荐高频关键词
 *   - 判重：高频关键词拥有更大的判重权重
 * 
 * 
 */
@Mapper
public interface KeywordDictMapper {

    /**
     * 插入或更新关键词（UPSERT 操作）
     * 
     * 如果指定分类下已存在相同关键词，则将 freq+1；
     * 如果不存在，则新增记录，freq 初始为 1。
     * 使用 MySQL 的 ON DUPLICATE KEY UPDATE 语法实现原子操作，
     * 避免并发写入时的竞态问题（先查后改可能丢更新）。
     * 
     *
     * @param word       关键词文本
     * @param categoryId 分类 ID
     * @return 受影响的行数（INSERT 返回 1，UPDATE 返回 2）
     */
    int insertOrUpdate(@Param("word") String word, @Param("categoryId") Integer categoryId);
}
