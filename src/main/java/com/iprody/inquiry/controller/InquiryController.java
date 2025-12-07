package com.iprody.inquiry.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping()
@Slf4j
public class InquiryController {

    @Value("${spring.kafka.topics.inquiry-topic}")
    private String inquiryTopic;

    private final KafkaTemplate<String, String> kafkaTemplate;

    public InquiryController(final KafkaTemplate<String,
            String> kafkaTemplateDi) {
        this.kafkaTemplate = kafkaTemplateDi;
    }

    @GetMapping("/inquiry")
    String testInquiry() {
        kafkaTemplate.send(inquiryTopic, "Inquiry");
        log.info("Request successfully sent to kafka topic: {}",
                inquiryTopic);
        return "Inquiry";
    }

    @GetMapping("/test")
    String test() {
        log.info("Test request received");
        return "Inquiry";
    }
}
