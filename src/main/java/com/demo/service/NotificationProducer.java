package com.demo.service;

import com.demo.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationProducer {

    private final KafkaTemplate<String, NotificationMessage> kafkaTemplate;

    public void send(String to, NotificationMessage msg) {
        kafkaTemplate.send("notification-topic", to, msg);
    }
}