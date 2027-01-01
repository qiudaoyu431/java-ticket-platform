package com.wangdian.ticket.entity;
import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
private Long id;
    private String username;
    private String password;
    private String role;
    private String skills;
    private Integer enabled;
    private LocalDateTime createdAt;
    
    public Long getId() { return id; }
    public void setId(Long v) { this.id=v; }
    public String getUsername() { return username; }
    public void setUsername(String v) { this.username=v; }
    public String getPassword() { return password; }
    public void setPassword(String v) { this.password=v; }
    public String getRole() { return role; }
    public void setRole(String v) { this.role=v; }
    public String getSkills() { return skills; }
    public void setSkills(String v) { this.skills=v; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer v) { this.enabled=v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt=v; }
}
