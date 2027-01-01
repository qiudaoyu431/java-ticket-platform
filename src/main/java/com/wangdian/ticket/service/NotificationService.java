package com.wangdian.ticket.service;
import com.wangdian.ticket.config.RabbitConfig;
import com.wangdian.ticket.entity.Notification;
import com.wangdian.ticket.mapper.NotificationMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
/** 通知落库 + RabbitMQ 异步投递；MQ 关闭/不可用时仅落库（降级开关）。 */
@Service
public class NotificationService {
    private final NotificationMapper mapper;
    private final RabbitTemplate rabbit;
    private final boolean rabbitEnabled;
    public NotificationService(NotificationMapper mapper, RabbitTemplate rabbit,
                               @Value("${app.features.rabbit-enabled:true}") boolean rabbitEnabled) {
        this.mapper = mapper; this.rabbit = rabbit; this.rabbitEnabled = rabbitEnabled;
    }
    public void notify(Long userId, Long ticketId, String type, String message) {
        Notification n = new Notification();
        n.setUserId(userId); n.setTicketId(ticketId); n.setType(type); n.setMessage(message); n.setIsRead(0);
        mapper.insert(n);
        if (rabbitEnabled) {
            try { rabbit.convertAndSend(RabbitConfig.SLA_QUEUE, type + "|" + ticketId + "|" + message); }
            catch (Exception ignored) { /* MQ 不可用不阻塞主流程，通知已落库 */ }
        }
    }
}
