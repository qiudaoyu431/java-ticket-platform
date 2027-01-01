package com.wangdian.ticket.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wangdian.ticket.common.ApiResponse;
import com.wangdian.ticket.entity.Ticket;
import com.wangdian.ticket.mapper.TicketMapper;
import com.wangdian.ticket.service.CacheService;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;
@RestController
@RequestMapping("/api/stats")
public class StatsController {
    private final TicketMapper ticketMapper;
    private final CacheService cache;
    private final ObjectMapper json = new ObjectMapper();
    public StatsController(TicketMapper t, CacheService c) { this.ticketMapper = t; this.cache = c; }
    /** 统计看板：真实聚合 + Redis 缓存 60 秒（工单变更时主动失效）。 */
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() throws Exception {
        String cached = cache.getOrLoad("stats:overview", Duration.ofSeconds(60), () -> {
            try { return json.writeValueAsString(compute()); }
            catch (Exception e) { throw new RuntimeException(e); }
        });
        @SuppressWarnings("unchecked")
        Map<String, Object> data = json.readValue(cached, Map.class);
        return ApiResponse.ok(data);
    }
    private Map<String, Object> compute() {
        List<Ticket> all = ticketMapper.selectList(null);
        long total = all.size();
        long resolved = all.stream().filter(t -> "RESOLVED".equals(t.getStatus()) || "CLOSED".equals(t.getStatus())).count();
        long breached = all.stream().filter(t -> Integer.valueOf(1).equals(t.getSlaBreached())).count();
        double avgHours = all.stream()
                .filter(t -> t.getResolvedAt() != null && t.getCreatedAt() != null)
                .mapToDouble(t -> Duration.between(t.getCreatedAt(), t.getResolvedAt()).toMinutes() / 60.0)
                .average().orElse(0);
        Map<String, Long> byStatus = new TreeMap<>(), byCategory = new TreeMap<>(), byPriority = new TreeMap<>();
        for (Ticket t : all) {
            byStatus.merge(t.getStatus(), 1L, Long::sum);
            byCategory.merge(t.getCategory(), 1L, Long::sum);
            byPriority.merge(t.getPriority(), 1L, Long::sum);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", total);
        m.put("resolved", resolved);
        m.put("resolveRate", total == 0 ? 0 : Math.round(resolved * 1000.0 / total) / 10.0);
        m.put("slaBreached", breached);
        m.put("avgResolveHours", Math.round(avgHours * 100) / 100.0);
        m.put("byStatus", byStatus);
        m.put("byCategory", byCategory);
        m.put("byPriority", byPriority);
        return m;
    }
}
