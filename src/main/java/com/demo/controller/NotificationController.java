package com.demo.controller;

import com.demo.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.demo.service.NotificationProducer;
import java.security.Principal;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final SimpMessagingTemplate messagingTemplate;

    //kafka producer to send notifications to a topic (optional, for demo purposes)
    private final NotificationProducer producer;


    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * REST endpoint (ADMIN only) to push a notification to a specific user.
     *
     * POST /api/notify/{username}
     * Body: "hi"
     *
     * SimpMessagingTemplate.convertAndSendToUser() routes to:
     *   /user/{username}/queue/notifications
     * which only that connected user is subscribed to.
     */
//    @PostMapping("/api/notify/{username}")
//    //@PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<Void> sendToUser(
//            @PathVariable String username,
//            @RequestBody String message,
//            Principal sender) {
//
//        log.info("Admin '{}' sending notification to user '{}'", sender.getName(), username);
//
//        var notification = new NotificationMessage(sender.getName(), message);
//
//        // ⬇️ THIS IS THE KEY LINE — routes ONLY to that specific user's queue
//        messagingTemplate.convertAndSendToUser(
//                username,
//                "/queue/notifications",
//                notification
//        );
//
//        return ResponseEntity.ok().build();
//    }


    //if user is online
    @GetMapping("/api/notifications")
    public List<Object> getNotifications(Principal principal) {


        //this is permanent storage for notifications, we can also use in-memory storage like list or map but that will be lost when the application restarts, so we are using redis as a persistent storage for notifications, we will store the notifications in redis with the key "notifications:{username}" and the value will be a list of notifications for that user, so when user fetches the notifications we will get the list of notifications from redis and return it to the user
        return redisTemplate.opsForList()
                .range(
                        "notifications:" + principal.getName(),
                        0,
                        -1
                );
    }


// 🔥 For demo purposes, we will send the notification to Kafka instead of directly to WebSocket.
    // in service layer, we will consume from Kafka and then send to WebSocket. This simulates a real-world scenario where notifications are processed asynchronously.
    @PostMapping("/api/notify/{username}")
    public ResponseEntity<Void> sendToUser(
            @PathVariable String username,
            @RequestBody String message,
            Principal sender) {

        log.info("Sending notification via Kafka from '{}' to '{}'", sender.getName(), username);

        NotificationMessage msg = new NotificationMessage(
                sender.getName(),
                message
        );

        // 🔥 ONLY Kafka (no WebSocket here)
        producer.send(username, msg);

        return ResponseEntity.ok().build();
    }


    /**
     * WebSocket message handler:
     * Client can also trigger notify from WS (for ADMIN users only).
     *
     * Client sends to /app/notify with body: { "to": "john", "message": "hi" }
     */
    @MessageMapping("/notify")
    //PreAuthorize("hasRole('ADMIN')")
    public void notifyViaWs(NotifyRequest request, Principal sender) {
        log.info("WS notify from '{}' to '{}'", sender.getName(), request.to());

        var notification = new NotificationMessage(sender.getName(), request.message());
        messagingTemplate.convertAndSendToUser(
                request.to(),
                "/queue/notifications",
                notification
        );
    }

    record NotifyRequest(String to, String message) {}
}
