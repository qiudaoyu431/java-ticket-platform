package com.wangdian.ticket;
import com.fasterxml.jackson.databind.*;
import com.wangdian.ticket.entity.Ticket;
import com.wangdian.ticket.mapper.TicketMapper;
import com.wangdian.ticket.service.TicketService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TicketPlatformTest {
    @Autowired MockMvc mvc;
    @Autowired TicketMapper ticketMapper;
    @Autowired TicketService ticketService;
    private final ObjectMapper json = new ObjectMapper();
    static String userToken, agentToken, adminToken;
    static long ticketId;

    private String login(String u, String p) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u + "\",\"password\":\"" + p + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("token").asText();
    }
    @Test @Order(1) void loginAndBadPassword() throws Exception {
        userToken = login("user1", "user123");
        agentToken = login("agent1", "agent123");
        adminToken = login("admin", "admin123");
        assertFalse(userToken.isBlank());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user1\",\"password\":\"wrong\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }
    @Test @Order(2) void createTicketAutoAssignBySkill() throws Exception {
        String body = mvc.perform(post("/api/tickets").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"VPN 连不上\",\"content\":\"在家办公 VPN 报错\",\"category\":\"network\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.assigneeId").isNumber())
                .andReturn().getResponse().getContentAsString();
        ticketId = json.readTree(body).path("data").path("id").asLong();
        // network 技能对应 agent1
        Ticket t = ticketMapper.selectById(ticketId);
        assertNotNull(t.getAssigneeId());
        assertNotNull(t.getSlaDeadline());
    }
    @Test @Order(3) void transitionStateMachineAndPermission() throws Exception {
        // 非法流转 ASSIGNED -> RESOLVED 应被拒绝
        mvc.perform(post("/api/tickets/" + ticketId + "/transition")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"target\":\"RESOLVED\"}"))
                .andExpect(status().isBadRequest());
        // 普通用户不能处理工单
        mvc.perform(post("/api/tickets/" + ticketId + "/transition")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"target\":\"PROCESSING\"}"))
                .andExpect(status().isBadRequest());
        // 合法流转 ASSIGNED -> PROCESSING -> RESOLVED
        mvc.perform(post("/api/tickets/" + ticketId + "/transition")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"target\":\"PROCESSING\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PROCESSING"));
        mvc.perform(post("/api/tickets/" + ticketId + "/transition")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"target\":\"RESOLVED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolvedAt").isNotEmpty());
    }
    @Test @Order(4) void knowledgeAskAndPermission() throws Exception {
        mvc.perform(get("/api/knowledge/ask").param("q", "VPN 连接失败怎么办")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sources[0].title").value("VPN 连接失败排查"));
        // 普通用户不能新增知识文章
        mvc.perform(post("/api/knowledge").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"content\":\"y\"}"))
                .andExpect(status().isForbidden());
    }
    @Test @Order(5) void slaBreachScanIdempotent() {
        Ticket t = new Ticket();
        t.setTitle("超时工单"); t.setCategory("software"); t.setPriority("URGENT");
        t.setStatus("ASSIGNED"); t.setCreatorId(1L); t.setAssigneeId(2L);
        t.setSlaDeadline(LocalDateTime.now().minusHours(1)); t.setSlaBreached(0);
        ticketMapper.insert(t);
        assertEquals(1, ticketService.scanSlaBreaches());
        assertEquals(0, ticketService.scanSlaBreaches(), "重复扫描不应重复提醒");
        assertEquals(1, ticketMapper.selectById(t.getId()).getSlaBreached());
    }
    @Test @Order(6) void statsOverview() throws Exception {
        mvc.perform(get("/api/stats/overview").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").isNumber())
                .andExpect(jsonPath("$.data.byStatus").isMap());
    }
}
