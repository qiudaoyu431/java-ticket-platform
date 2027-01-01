package com.wangdian.ticket.config;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.*;
@Configuration
public class RabbitConfig {
    public static final String SLA_QUEUE = "ticket.sla.reminder";
    @Bean public Queue slaQueue() { return QueueBuilder.durable(SLA_QUEUE).build(); }
}
