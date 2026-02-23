package com.referralbridge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class ReferralBridgeApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReferralBridgeApplication.class, args);
    }
}
