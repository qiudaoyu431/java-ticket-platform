package com.wangdian.ticket.config;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wangdian.ticket.entity.SysUser;
import com.wangdian.ticket.mapper.SysUserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
/** 首次启动写入示例账号（密码 BCrypt 存储），已存在则跳过。 */
@Component
public class DataInitializer implements CommandLineRunner {
    private final SysUserMapper userMapper;
    private final PasswordEncoder encoder;
    public DataInitializer(SysUserMapper userMapper, PasswordEncoder encoder) {
        this.userMapper = userMapper; this.encoder = encoder;
    }
    @Override
    public void run(String... args) {
        seed("admin", "admin123", "ADMIN", "");
        seed("agent1", "agent123", "AGENT", "network,account");
        seed("agent2", "agent123", "AGENT", "software,hardware");
        seed("user1", "user123", "USER", "");
    }
    private void seed(String username, String raw, String role, String skills) {
        Long n = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (n == 0) {
            SysUser u = new SysUser();
            u.setUsername(username); u.setPassword(encoder.encode(raw));
            u.setRole(role); u.setSkills(skills); u.setEnabled(1);
            userMapper.insert(u);
        }
    }
}
