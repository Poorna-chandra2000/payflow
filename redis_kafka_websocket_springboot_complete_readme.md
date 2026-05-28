# Spring Boot + Kafka + Redis + WebSocket + JWT

# Complete Production-Style Notification System Guide

---

# 1. Overview

This project demonstrates a scalable real-time notification architecture using:

- Spring Boot
- Kafka
- Redis
- WebSocket (STOMP)
- JWT Authentication
- Docker
- H2/Postgres

The system supports:

- Real-time notifications
- Async event-driven processing
- Per-user messaging
- Redis persistence/cache
- Kafka decoupling
- JWT-secured WebSocket connections
- Horizontal scalability

---

# 2. Architecture

```text
Client
   ↓
REST API / WebSocket
   ↓
Spring Boot
   ↓
Kafka Producer
   ↓
Kafka Topic
   ↓
Kafka Consumer
   ↓
Redis Storage
   ↓
WebSocket Delivery
```

---

# 3. Why Kafka?

Kafka is NOT just for notifications.

Kafka is used for:

- Notifications
- Payments
- Orders
- Analytics
- Logs
- Recommendations
- Real-time streaming
- Fraud detection
- Inventory updates
- AI pipelines
- Microservices communication

Kafka helps because:

- asynchronous processing
- high throughput
- fault tolerance
- replayability
- horizontal scaling
- decoupled architecture

Example:

```text
User places order
    ↓
Kafka Event
    ├── Inventory Service
    ├── Analytics Service
    ├── Email Service
    ├── Notification Service
    └── Recommendation Service
```

---

# 4. Why Redis?

Redis is an in-memory datastore.

Redis is used for:

- caching
- notification storage
- sessions
- leaderboard systems
- rate limiting
- API caching
- presence tracking
- pub/sub

Why Redis?

- extremely fast
- memory-based
- supports TTL
- distributed caching
- pub/sub support

---

# 5. Why WebSocket?

HTTP is request-response.

WebSocket is full duplex.

WebSocket allows:

- real-time notifications
- live chat
- stock updates
- multiplayer games
- dashboards
- AI streaming

---

# 6. Technology Responsibilities

| Technology | Responsibility |
|---|---|
| Spring Boot | API + Business Logic |
| Kafka | Async Event Streaming |
| Redis | Fast Storage + Cache |
| WebSocket | Realtime Delivery |
| JWT | Authentication |
| Docker | Containerization |

---

# 7. Docker Compose

```yaml
services:

  kafka:
    image: apache/kafka:latest

    container_name: kafka

    ports:
      - "9092:9092"

    environment:
      KAFKA_NODE_ID: 1

      KAFKA_PROCESS_ROLES: broker,controller

      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093

      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092

      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT

      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER

      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093

      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1


  redis:
    image: redis:latest

    container_name: redis

    ports:
      - "6379:6379"
```

Run:

```bash
docker compose up -d
```

Check:

```bash
docker ps
```

---

# 8. Maven Dependencies

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.kafka</groupId>
    <artifactId>spring-kafka</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
```

---

# 9. Application YAML

```yaml
server:
  port: 8081

spring:

  datasource:
    url: jdbc:h2:mem:demodb
    driver-class-name: org.h2.Driver
    username: sa
    password:

  h2:
    console:
      enabled: true

  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: false

  kafka:
    bootstrap-servers: localhost:9092

    consumer:
      group-id: notification-group
      auto-offset-reset: earliest

      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer

      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer

      properties:
        spring.json.trusted.packages: "*"

    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer

      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer

  redis:
    host: localhost
    port: 6379
```

---

# 10. Redis Configuration

```java
package com.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(
            RedisConnectionFactory factory
    ) {

        RedisTemplate<String, Object> template =
                new RedisTemplate<>();

        template.setConnectionFactory(factory);

        template.setKeySerializer(
                new StringRedisSerializer()
        );

        template.setValueSerializer(
                new GenericJackson2JsonRedisSerializer()
        );

        return template;
    }
}
```

---

# 11. Notification DTO

```java
package com.demo.dto;

public record NotificationMessage(
        String from,
        String message
) {
}
```

---

# 12. Kafka Producer

```java
package com.demo.service;

import com.demo.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationProducer {

    private final KafkaTemplate<String, NotificationMessage>
            kafkaTemplate;

    public void send(String to, NotificationMessage msg) {

        kafkaTemplate.send(
                "notification-topic",
                to,
                msg
        );
    }
}
```

---

# 13. Kafka Consumer

```java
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

    private final RedisTemplate<String, Object>
            redisTemplate;

    @KafkaListener(topics = "notification-topic")
    public void consume(
            NotificationMessage msg,

            @Header(KafkaHeaders.RECEIVED_KEY)
            String username
    ) {

        log.info("Kafka received: {}", msg);

        redisTemplate.opsForList()
                .leftPush(
                        "notifications:" + username,
                        msg.from() + ": " + msg.message()
                );

        messagingTemplate.convertAndSendToUser(
                username,
                "/queue/notifications",
                msg
        );
    }
}
```

---

# 14. Notification Controller

```java
package com.demo.controller;

import com.demo.dto.NotificationMessage;
import com.demo.service.NotificationProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@Slf4j
@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationProducer producer;

    @PostMapping("/api/notify/{username}")
    public ResponseEntity<Void> sendToUser(
            @PathVariable String username,
            @RequestBody String message,
            Principal sender
    ) {

        log.info(
                "Sending notification via Kafka from '{}' to '{}'",
                sender.getName(),
                username
        );

        NotificationMessage msg =
                new NotificationMessage(
                        sender.getName(),
                        message
                );

        producer.send(username, msg);

        return ResponseEntity.ok().build();
    }
}
```

---

# 15. WebSocket Configuration

```java
@Override
public void configureMessageBroker(
        MessageBrokerRegistry registry
) {

    registry.enableSimpleBroker(
            "/topic",
            "/queue"
    );

    registry.setApplicationDestinationPrefixes(
            "/app"
    );

    registry.setUserDestinationPrefix(
            "/user"
    );
}
```

---

# 16. WebSocket Flow

```text
Client subscribes:

/user/queue/notifications

Server sends:

convertAndSendToUser(
    username,
    "/queue/notifications",
    msg
)
```

---

# 17. JWT WebSocket Authentication

Flow:

```text
Client connects:
ws://localhost:8081/ws?token=JWT

Handshake Interceptor validates JWT

Username extracted

Principal created

Spring maps user session
```

---

# 18. Redis Notification Storage

Stored keys:

```text
notifications:bob
notifications:alice
```

Check Redis:

```bash
docker exec -it redis redis-cli
```

```bash
KEYS *
```

```bash
LRANGE notifications:bob 0 -1
```

---

# 19. API Caching with Redis

Enable caching:

```java
@EnableCaching
```

Cache example:

```java
@Cacheable(value = "users", key = "#id")
public User getUser(Long id) {
    return userRepository.findById(id)
            .orElseThrow();
}
```

---

# 20. Bulk API Caching

DO NOT cache millions of rows directly.

Use pagination.

```java
@Cacheable(
    value = "users",
    key = "#page + '-' + #size"
)
public Page<User> getUsers(
        int page,
        int size
) {
    return userRepository.findAll(
            PageRequest.of(page, size)
    );
}
```

---

# 21. Common Problems Solved

## Kafka Container Name Conflict

Error:

```text
container name already in use
```

Fix:

```bash
docker rm -f kafka
```

---

## Kafka Deserializer Errors

Fix:

```yaml
value-deserializer:
  org.springframework.kafka.support.serializer.JsonDeserializer
```

---

## Redis Instant Serialization Error

Simplest Fix:

Remove Instant from Redis storage.

---

## Main Class Not Found

Run:

```bash
mvn clean compile
```

Check package:

```java
package com.demo;
```

---

# 22. Scaling to Millions

Current architecture supports:

- horizontal scaling
- async processing
- realtime messaging
- distributed cache

For massive scale:

- Kafka partitions
- Redis cluster
- WebSocket gateway
- Load balancer
- Kubernetes
- PostgreSQL
- Dedicated notification workers

---

# 23. Real Production Architecture

```text
API Gateway
     ↓
Spring Boot Services
     ↓
Kafka Cluster
     ↓
Consumers
     ↓
Redis Cluster
     ↓
WebSocket Gateway
     ↓
Clients
```

---

# 24. Future Improvements

You can later add:

- PostgreSQL persistence
- Retry queues
- Dead letter queues
- Redis Streams
- Kafka Streams
- ELK logging
- Prometheus
- Grafana
- Kubernetes
- OAuth2
- API Gateway
- Rate limiting
- Microservices

---

# 25. Final Learning Summary

You implemented:

- JWT Authentication
- Kafka Producer
- Kafka Consumer
- Redis Integration
- Redis Notification Storage
- WebSocket STOMP
- Per-user notifications
- Async event architecture
- Dockerized services
- API caching
- Scalable backend design

This is already much closer to real distributed backend systems than basic CRUD applications.

## Note for readers: redis caching configuration and usage is included in the codebase but not fully covered in this README. You can explore the code to see how Redis is used for caching and notification storage.

Since you already integrated Redis, enabling caching in Spring Boot is very easy.

---

# 🚀 1. Add Cache Dependency

In `pom.xml`:

```xml id="c1"
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
```

---

# 🚀 2. Enable Caching

In your main class:

```java id="c2"
package com.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

---

# 🚀 3. Add Redis Cache Config

Create:

```java id="c3"
package com.demo.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.time.Duration;

@Configuration
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(
            RedisConnectionFactory factory
    ) {

        RedisCacheConfiguration config =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(10));

        return RedisCacheManager.builder(factory)
                .cacheDefaults(config)
                .build();
    }
}
```

---

# 🚀 4. Use `@Cacheable`

Example:

```java id="c4"
@Service
public class UserService {

    @Cacheable(value = "users", key = "#id")
    public User getUser(Long id) {

        System.out.println("FETCHING FROM DB");

        return userRepository.findById(id)
                .orElseThrow();
    }
}
```

---

# 🧠 WHAT HAPPENS

First request:

```text id="c5"
DB HIT
```

Second request:

```text id="c6"
REDIS HIT
```

No database call.

---

# 🚀 5. Auto Evict Cache on Update

```java id="c7"
@CacheEvict(value = "users", key = "#id")
public void deleteUser(Long id) {
    userRepository.deleteById(id);
}
```

OR:

```java id="c8"
@CachePut(value = "users", key = "#user.id")
public User updateUser(User user) {
    return userRepository.save(user);
}
```

---

# 🚀 REAL PRODUCTION USAGE

Netflix, Uber, Amazon use Redis caching heavily for:

* session caching
* API response caching
* rate limiting
* leaderboard systems
* notification state
* feed caching
* recommendation caching

---

# 🚀 YOUR CURRENT ARCHITECTURE

You now have:

```text id="arch"
Spring Boot
  ↓
Kafka
  ↓
WebSocket
  ↓
Redis
   ├── notifications
   ├── caching
   ├── session store
   ├── rate limiting
   └── presence tracking
```

✅ Store notification with an ID
✅ Frontend tells backend which notification was read
✅ Backend removes only that notification

Step 1 — Create proper Notification object

Instead of plain string:

msg.from() + ": " + msg.message()

store full object.

Example:

public record NotificationMessage(
String id,
String from,
String message
) {}
Step 2 — Generate ID while sending

Controller:

NotificationMessage msg = new NotificationMessage(
UUID.randomUUID().toString(),
sender.getName(),
message
);
Step 3 — Store in Redis
redisTemplate.opsForList()
.leftPush(
"notifications:" + username,
msg
);

Now Redis contains:

[
{
"id":"123",
"from":"admin",
"message":"hello"
},
{
"id":"456",
"from":"admin",
"message":"welcome"
}
]
Step 4 — Fetch notifications
@GetMapping("/api/notifications")
public List<Object> getNotifications(Principal principal) {

    return redisTemplate.opsForList()
            .range(
                    "notifications:" + principal.getName(),
                    0,
                    -1
            );
}
Step 5 — Remove specific notification after read

This is the important part.

Redis LIST supports:

remove(key, count, value)
Read/Delete API
@DeleteMapping("/api/notifications/{id}")
public ResponseEntity<Void> deleteNotification(
@PathVariable String id,
Principal principal
) {

    String key = "notifications:" + principal.getName();

    List<Object> notifications =
            redisTemplate.opsForList()
                    .range(key, 0, -1);

    if (notifications != null) {

        for (Object obj : notifications) {

            NotificationMessage msg =
                    (NotificationMessage) obj;

            if (msg.id().equals(id)) {

                redisTemplate.opsForList()
                        .remove(key, 1, msg);

                break;
            }
        }
    }

    return ResponseEntity.ok().build();
}
Flow
Notification stored
↓
Frontend fetches
↓
User opens/read notification
↓
Frontend calls DELETE API
↓
Redis removes only that notification
Frontend example

After user clicks notification:

await fetch(`/api/notifications/${id}`, {
method: "DELETE"
});
Important Note

For production systems:

Redis LIST is not ideal for this.

Better:

Storage	Better Structure
Redis	HASH / Sorted Set
Database	PostgreSQL/MySQL

Because removing from LIST is inefficient for huge systems.

Better scalable structure

Real apps usually use:

notification:{userId}:{notificationId}

or DB table:

notifications

with:

id
user_id
message
read
created_at

Then:

UPDATE notifications
SET read = true
WHERE id = ?

instead of deleting.

Recommended for YOU

For learning:

✅ Redis LIST is fine

For real production:

✅ PostgreSQL + Redis cache is better

because notifications are usually permanent history, not temporary queue items.


That is already a strong distributed backend architecture.


