package com.wangdian.ticket;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication
@EnableScheduling
@MapperScan("com.wangdian.ticket.mapper")
public class TicketApplication {
    public static void main(String[] args) { SpringApplication.run(TicketApplication.class, args); }
}
