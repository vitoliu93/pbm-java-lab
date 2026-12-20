package com.pbm.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.pbm")
public class PbmOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(PbmOrderApplication.class, args);
    }
}
