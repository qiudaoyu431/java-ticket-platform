package com.wangdian.ticket.entity;
import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
@TableName("knowledge_article")
public class KnowledgeArticle {
    @TableId(type = IdType.AUTO)
private Long id;
    private String title;
    private String content;
    private String category;
    private String keywords;
    private Long authorId;
    private Long viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public Long getId() { return id; }
    public void setId(Long v) { this.id=v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title=v; }
    public String getContent() { return content; }
    public void setContent(String v) { this.content=v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category=v; }
    public String getKeywords() { return keywords; }
    public void setKeywords(String v) { this.keywords=v; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long v) { this.authorId=v; }
    public Long getViewCount() { return viewCount; }
    public void setViewCount(Long v) { this.viewCount=v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt=v; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime v) { this.updatedAt=v; }
}
