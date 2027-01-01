package com.wangdian.ticket.service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
public class SlaScanJob {
    private final TicketService ticketService;
    public SlaScanJob(TicketService ticketService) { this.ticketService = ticketService; }
    @Scheduled(fixedDelayString = "${app.sla.scan-interval-ms:60000}")
    public void scan() { ticketService.scanSlaBreaches(); }
}
