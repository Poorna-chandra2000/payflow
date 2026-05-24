package com.demo.service;

import com.demo.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationConsumer {

    private final SimpMessagingTemplate messagingTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

//    @KafkaListener(topics = "notification-topic")
//    public void consume(
//            NotificationMessage msg,
//
//            @Header(KafkaHeaders.RECEIVED_KEY)
//            String username
//    ) {
//
//        log.info("Kafka received: {}", msg);
//        log.info("Target user: {}", username);
//
//        // 🔴 Store per-user history
//        redisTemplate.opsForList()
//                .leftPush("notifications:" + username, msg);
//
//        // 🟢 Send ONLY to that user
//        messagingTemplate.convertAndSendToUser(
//                username,
//                "/queue/notifications",
//                msg
//        );
//    }

    @KafkaListener(topics = "notification-topic")
    public void consume(
            NotificationMessage msg,

            @Header(KafkaHeaders.RECEIVED_KEY)
            String username
    ) {

        log.info("Kafka received: {}", msg);

        // Redis simple storage
        redisTemplate.opsForList()
                .leftPush(
                        "notifications:" + username,
                        msg.from() + ": " + msg.message()
                );

        // WebSocket delivery
        messagingTemplate.convertAndSendToUser(
                username,
                "/queue/notifications",
                msg
        );
    }
}