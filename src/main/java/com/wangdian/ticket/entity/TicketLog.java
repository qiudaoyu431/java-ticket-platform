package com.wangdian.ticket.entity;
import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
@TableName("ticket_log")
public class TicketLog {
    @TableId(type = IdType.AUTO)
private Long id;
    private Long ticketId;
    private Long operatorId;
    private String action;
    private String detail;
    private LocalDateTime createdAt;
    
    public Long getId() { return id; }
    public void setId(Long v) { this.id=v; }
    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long v) { this.ticketId=v; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long v) { this.operatorId=v; }
    public String getAction() { return action; }
    public void setAction(String v) { this.action=v; }
    public String getDetail() { return detail; }
    public void setDetail(String v) { this.detail=v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt=v; }
}
