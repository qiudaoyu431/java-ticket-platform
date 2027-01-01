package com.wangdian.ticket.controller;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wangdian.ticket.common.*;
import com.wangdian.ticket.entity.SysUser;
import com.wangdian.ticket.mapper.SysUserMapper;
import com.wangdian.ticket.security.JwtUtil;
import com.wangdian.ticket.service.CacheService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.Map;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final SysUserMapper userMapper;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;
    private final CacheService cache;
    public AuthController(SysUserMapper u, PasswordEncoder e, JwtUtil j, CacheService c) {
        this.userMapper = u; this.encoder = e; this.jwtUtil = j; this.cache = c;
    }
    public record RegisterReq(@NotBlank @Size(min = 3, max = 32) String username,
                              @NotBlank @Size(min = 6, max = 64) String password) {}
    public record LoginReq(@NotBlank String username, @NotBlank String password) {}
    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@Valid @RequestBody RegisterReq req) {
        Long n = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.username()));
        if (n > 0) throw new BizException(400, "用户名已存在");
        SysUser u = new SysUser();
        u.setUsername(req.username()); u.setPassword(encoder.encode(req.password()));
        u.setRole("USER"); u.setSkills(""); u.setEnabled(1);
        userMapper.insert(u);
        return ApiResponse.ok(Map.of("id", u.getId(), "username", u.getUsername(), "role", u.getRole()));
    }
    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginReq req) {
        if (!cache.tryAcquire("login:limit:" + req.username(), 20, Duration.ofMinutes(1)))
            throw new BizException(429, "登录尝试过于频繁，请稍后再试");
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.username()));
        if (u == null || !encoder.matches(req.password(), u.getPassword()))
            throw new BizException(401, "用户名或密码错误");
        String token = jwtUtil.generate(u.getId(), u.getUsername(), u.getRole());
        return ApiResponse.ok(Map.of("token", token, "username", u.getUsername(), "role", u.getRole(), "id", u.getId()));
    }
}
