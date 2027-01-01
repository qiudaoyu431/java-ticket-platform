package com.wangdian.ticket.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wangdian.ticket.common.BizException;
import com.wangdian.ticket.entity.*;
import com.wangdian.ticket.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class TicketService {
    private final TicketMapper ticketMapper;
    private final SysUserMapper userMapper;
    private final TicketLogMapper logMapper;
    private final NotificationService notificationService;
    private final CacheService cache;
    public TicketService(TicketMapper t, SysUserMapper u, TicketLogMapper l,
                         NotificationService n, CacheService c) {
        this.ticketMapper = t; this.userMapper = u; this.logMapper = l;
        this.notificationService = n; this.cache = c;
    }
    /** SLA 时限（小时）：按优先级分级。 */
    public static long slaHours(String priority) {
        return switch (priority) {
            case "URGENT" -> 4; case "HIGH" -> 8; case "LOW" -> 72; default -> 24;
        };
    }
    @Transactional
    public Ticket create(Long creatorId, String title, String content, String category, String priority) {
        Ticket t = new Ticket();
        t.setTitle(title); t.setContent(content); t.setCategory(category); t.setPriority(priority);
        t.setCreatorId(creatorId);
        t.setSlaDeadline(LocalDateTime.now().plusHours(slaHours(priority)));
        t.setSlaBreached(0);
        Long assignee = autoAssign(category);
        t.setAssigneeId(assignee);
        t.setStatus(assignee == null ? "PENDING" : "ASSIGNED");
        ticketMapper.insert(t);
        log(t.getId(), creatorId, "CREATE", "创建工单，优先级=" + priority);
        if (assignee != null) {
            log(t.getId(), null, "AUTO_ASSIGN", "按技能+负载自动分派给客服 id=" + assignee);
            notificationService.notify(assignee, t.getId(), "ASSIGNED", "新工单待处理: " + title);
        }
        cache.evict("stats:overview");
        return t;
    }
    /**
     * 自动分派：先按技能标签匹配工单分类，再选当前未结工单最少的客服（负载均衡）；
     * 无技能匹配时退化为全体客服中负载最低者；无客服返回 null 进入待分派池。
     */
    public Long autoAssign(String category) {
        List<SysUser> agents = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "AGENT").eq(SysUser::getEnabled, 1));
        if (agents.isEmpty()) return null;
        List<SysUser> matched = agents.stream()
                .filter(a -> a.getSkills() != null && Arrays.asList(a.getSkills().split(",")).contains(category))
                .toList();
        List<SysUser> pool = matched.isEmpty() ? agents : matched;
        return pool.stream().min(Comparator.comparingLong(a -> openCount(a.getId())))
                .map(SysUser::getId).orElse(null);
    }
    private long openCount(Long agentId) {
        return ticketMapper.selectCount(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getAssigneeId, agentId)
                .notIn(Ticket::getStatus, "RESOLVED", "CLOSED"));
    }
    /** 状态流转状态机：合法迁移校验，非法直接拒绝。 */
    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
            "PENDING", Set.of("ASSIGNED", "CLOSED"),
            "ASSIGNED", Set.of("PROCESSING", "CLOSED"),
            "PROCESSING", Set.of("RESOLVED", "ASSIGNED"),
            "RESOLVED", Set.of("CLOSED", "PROCESSING"),
            "CLOSED", Set.of());
    @Transactional
    public Ticket transition(Long ticketId, Long operatorId, String role, String target) {
        Ticket t = ticketMapper.selectById(ticketId);
        if (t == null) throw new BizException(404, "工单不存在");
        if (!TRANSITIONS.getOrDefault(t.getStatus(), Set.of()).contains(target))
            throw new BizException(400, "非法状态流转: " + t.getStatus() + " -> " + target);
        if ("USER".equals(role) && !"CLOSED".equals(target))
            throw new BizException(403, "普通用户只能关闭自己的工单");
        t.setStatus(target);
        t.setUpdatedAt(LocalDateTime.now());
        if ("RESOLVED".equals(target)) t.setResolvedAt(LocalDateTime.now());
        ticketMapper.updateById(t);
        log(ticketId, operatorId, "TRANSITION", "状态流转 -> " + target);
        cache.evict("stats:overview");
        return t;
    }
    public void log(Long ticketId, Long operatorId, String action, String detail) {
        TicketLog l = new TicketLog();
        l.setTicketId(ticketId); l.setOperatorId(operatorId); l.setAction(action); l.setDetail(detail);
        logMapper.insert(l);
    }
    /** SLA 超时扫描：未结且已过截止时间的工单标记违约并提醒处理人（幂等：只提醒一次）。 */
    @Transactional
    public int scanSlaBreaches() {
        List<Ticket> overdue = ticketMapper.selectList(new LambdaQueryWrapper<Ticket>()
                .notIn(Ticket::getStatus, "RESOLVED", "CLOSED")
                .lt(Ticket::getSlaDeadline, LocalDateTime.now())
                .eq(Ticket::getSlaBreached, 0));
        for (Ticket t : overdue) {
            t.setSlaBreached(1);
            ticketMapper.updateById(t);
            log(t.getId(), null, "SLA_BREACH", "超过 SLA 截止时间 " + t.getSlaDeadline());
            notificationService.notify(t.getAssigneeId(), t.getId(), "SLA_BREACH",
                    "工单超时未处理: " + t.getTitle());
        }
        return overdue.size();
    }
}
