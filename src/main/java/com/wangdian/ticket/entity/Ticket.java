package com.wangdian.ticket.entity;
import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
@TableName("ticket")
public class Ticket {
    @TableId(type = IdType.AUTO)
private Long id;
    private String title;
    private String content;
    private String category;
    private String priority;
    private String status;
    private Long creatorId;
    private Long assigneeId;
    private LocalDateTime slaDeadline;
    private Integer slaBreached;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;
    
    public Long getId() { return id; }
    public void setId(Long v) { this.id=v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title=v; }
    public String getContent() { return content; }
    public void setContent(String v) { this.content=v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category=v; }
    public String getPriority() { return priority; }
    public void setPriority(String v) { this.priority=v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status=v; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long v) { this.creatorId=v; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long v) { this.assigneeId=v; }
    public LocalDateTime getSlaDeadline() { return slaDeadline; }
    public void setSlaDeadline(LocalDateTime v) { this.slaDeadline=v; }
    public Integer getSlaBreached() { return slaBreached; }
    public void setSlaBreached(Integer v) { this.slaBreached=v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt=v; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime v) { this.updatedAt=v; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime v) { this.resolvedAt=v; }
}
