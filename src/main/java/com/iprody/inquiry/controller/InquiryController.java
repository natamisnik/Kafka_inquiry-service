package com.iprody.inquiry.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/inquiry")
public class InquiryController {

    @Value("${spring.kafka.topics.inquiry-topic}")
    private String inquiryTopic;

    private final KafkaTemplate<String, String> kafkaTemplate;

    public InquiryController(final KafkaTemplate<String,
            String> kafkaTemplateDi) {
        this.kafkaTemplate = kafkaTemplateDi;
    }

    @GetMapping
    String testInquiry() {
        kafkaTemplate.send(inquiryTopic, "Inquiry");
        return "Inquiry";
    }
}
