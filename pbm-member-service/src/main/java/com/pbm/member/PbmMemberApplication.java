package com.pbm.member;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.pbm")
public class PbmMemberApplication {

    public static void main(String[] args) {
        SpringApplication.run(PbmMemberApplication.class, args);
    }
}
