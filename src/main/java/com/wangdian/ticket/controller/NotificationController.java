package com.wangdian.ticket.controller;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wangdian.ticket.common.ApiResponse;
import com.wangdian.ticket.entity.Notification;
import com.wangdian.ticket.mapper.NotificationMapper;
import com.wangdian.ticket.security.JwtAuthFilter.LoginUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationMapper mapper;
    public NotificationController(NotificationMapper mapper) { this.mapper = mapper; }
    @GetMapping
    public ApiResponse<List<Notification>> mine(@AuthenticationPrincipal LoginUser me) {
        return ApiResponse.ok(mapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, me.id()).orderByDesc(Notification::getId).last("LIMIT 50")));
    }
}
