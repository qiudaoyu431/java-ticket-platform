package com.wangdian.ticket.entity;
import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
@TableName("notification")
public class Notification {
    @TableId(type = IdType.AUTO)
private Long id;
    private Long userId;
    private Long ticketId;
    private String type;
    private String message;
    private Integer isRead;
    private LocalDateTime createdAt;
    
    public Long getId() { return id; }
    public void setId(Long v) { this.id=v; }
    public Long getUserId() { return userId; }
    public void setUserId(Long v) { this.userId=v; }
    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long v) { this.ticketId=v; }
    public String getType() { return type; }
    public void setType(String v) { this.type=v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { this.message=v; }
    public Integer getIsRead() { return isRead; }
    public void setIsRead(Integer v) { this.isRead=v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt=v; }
}
