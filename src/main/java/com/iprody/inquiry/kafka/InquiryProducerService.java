package com.iprody.inquiry.kafka;

import com.iprody.inquiry.kafka.dto.ArrangementEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class InquiryProducerService {

    private final KafkaTemplate<String, ArrangementEvent> kafkaTemplate;

    @Value("${spring.kafka.topics.inquiry-to-arrangement-topic}")
    private String inquiryToArrangementTopic;

    public void send(final ArrangementEvent arrangementEvent) {
        var key = arrangementEvent.profileRefId().toString();
        log.debug("Sending to topic {} message {} with key {}", inquiryToArrangementTopic, arrangementEvent, key);
        kafkaTemplate.send(inquiryToArrangementTopic, key, arrangementEvent);
    }
}
