package com.wangdian.ticket.controller;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wangdian.ticket.common.*;
import com.wangdian.ticket.entity.*;
import com.wangdian.ticket.mapper.*;
import com.wangdian.ticket.security.JwtAuthFilter.LoginUser;
import com.wangdian.ticket.service.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService ticketService;
    private final TicketMapper ticketMapper;
    private final TicketLogMapper logMapper;
    public TicketController(TicketService s, TicketMapper t, TicketLogMapper l) {
        this.ticketService = s; this.ticketMapper = t; this.logMapper = l;
    }
    public record CreateReq(@NotBlank @Size(max = 200) String title,
                            @Size(max = 5000) String content,
                            @NotBlank String category,
                            @Pattern(regexp = "LOW|MEDIUM|HIGH|URGENT") String priority) {}
    public record TransitionReq(@NotBlank String target) {}
    @PostMapping
    public ApiResponse<Ticket> create(@AuthenticationPrincipal LoginUser me,
                                      @Valid @RequestBody CreateReq req) {
        return ApiResponse.ok(ticketService.create(me.id(), req.title(), req.content(),
                req.category(), req.priority() == null ? "MEDIUM" : req.priority()));
    }
    /** 列表分页：管理员看全部，客服看分派给自己的，普通用户看自己创建的。 */
    @GetMapping
    public ApiResponse<Page<Ticket>> list(@AuthenticationPrincipal LoginUser me,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category) {
        LambdaQueryWrapper<Ticket> q = new LambdaQueryWrapper<Ticket>().orderByDesc(Ticket::getId);
        if ("USER".equals(me.role())) q.eq(Ticket::getCreatorId, me.id());
        else if ("AGENT".equals(me.role())) q.eq(Ticket::getAssigneeId, me.id());
        if (status != null) q.eq(Ticket::getStatus, status);
        if (category != null) q.eq(Ticket::getCategory, category);
        return ApiResponse.ok(ticketMapper.selectPage(new Page<>(page, Math.min(size, 100)), q));
    }
    @GetMapping("/{id}")
    public ApiResponse<Ticket> detail(@PathVariable Long id) {
        Ticket t = ticketMapper.selectById(id);
        if (t == null) throw new BizException(404, "工单不存在");
        return ApiResponse.ok(t);
    }
    @PostMapping("/{id}/transition")
    public ApiResponse<Ticket> transition(@AuthenticationPrincipal LoginUser me, @PathVariable Long id,
                                          @Valid @RequestBody TransitionReq req) {
        return ApiResponse.ok(ticketService.transition(id, me.id(), me.role(), req.target()));
    }
    @GetMapping("/{id}/logs")
    public ApiResponse<List<TicketLog>> logs(@PathVariable Long id) {
        return ApiResponse.ok(logMapper.selectList(new LambdaQueryWrapper<TicketLog>()
                .eq(TicketLog::getTicketId, id).orderByAsc(TicketLog::getId)));
    }
}
