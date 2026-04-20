package com.example.survivalbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SurvivalBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(SurvivalBotApplication.class, args);
    }

}
