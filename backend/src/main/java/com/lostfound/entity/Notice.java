package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 公告/通知实体 —— 管理员发布的系统公告或通知信息
 * 
 * 公告用于向全体用户传达系统规则、注意事项、失物招领活动等。
 * 支持置顶（isTop）和草稿/发布（status）状态，管理员可在发布前预览草稿。
 * 
 */
@Data
public class Notice {

    /** 公告主键 */
    private Long id;

    /** 公告标题 */
    private String title;

    /** 公告正文内容（支持富文本/Markdown） */
    private String content;

    /** 发布者用户ID（管理员） */
    private Long publisherId;

    /**
     * 是否置顶 —— 0：不置顶；1：置顶（置顶公告显示在列表最前面）
     */
    private Integer isTop;

    /**
     * 公告状态 —— 0：草稿（未发布，仅发布者可见）；
     * 1：已发布（对全体用户可见）
     */
    private Integer status;

    /** 创建/撰写时间 */
    private LocalDateTime createTime;

    /** 最后修改/发布时间 */
    private LocalDateTime updateTime;
}
