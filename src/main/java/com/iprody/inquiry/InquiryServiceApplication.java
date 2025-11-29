package com.iprody.inquiry;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.iprody.inquiry"})
public class InquiryServiceApplication {
    public static void main(final String[] args) {
        SpringApplication.run(InquiryServiceApplication.class, args);
    }
}
