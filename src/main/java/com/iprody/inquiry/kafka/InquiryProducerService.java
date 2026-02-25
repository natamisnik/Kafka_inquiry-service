package com.iprody.inquiry.kafka;

import com.iprody.inquiry.kafka.dto.ArrangementEvent;
import com.iprody.inquiry.kafka.dto.SagaCompensateEvent;
import com.iprody.inquiry.kafka.dto.SagaInquiryEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class InquiryProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${spring.kafka.topics.inquiry-to-arrangement-topic}")
    private String inquiryToArrangementTopic;

    @Value("${spring.kafka.topics.saga-inquiry-started-topic}")
    private String sagaStartTopic;

    @Value("${spring.kafka.topics.saga-compensate-topic}")
    private String sagaCompensateTopic;

    public void notifyArrangementServiceInquiryPaid(final  ArrangementEvent arrangementEvent) {
        var key = arrangementEvent.profileRefId().toString();
        log.debug("Sending to topic {} message {} with key {}", inquiryToArrangementTopic, arrangementEvent, key);
        kafkaTemplate.send(inquiryToArrangementTopic, key, arrangementEvent);
    }

    public void triggerSagaStart(final SagaInquiryEvent sagaEvent) {
        var key = sagaEvent.inquiryRefId().toString();
        log.debug("Sending to topic {} message {} with key {}", sagaStartTopic, sagaEvent, key);
        kafkaTemplate.send(sagaStartTopic, key, sagaEvent);
    }

    public void triggerSagaCompensate(final SagaCompensateEvent sagaEvent) {
        var key = sagaEvent.inquiryRefId().toString();
        log.debug("Sending to topic {} message {} with key {}", sagaCompensateTopic, sagaEvent, key);
        kafkaTemplate.send(sagaCompensateTopic, key, sagaEvent);
    }
}
