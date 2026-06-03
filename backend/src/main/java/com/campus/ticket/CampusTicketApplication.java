package com.campus.ticket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampusTicketApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusTicketApplication.class, args);
    }
}
