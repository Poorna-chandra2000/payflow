# Redis Operations Guide

This document covers the essential Redis operations, from basic CLI commands to Spring Boot implementation patterns.

## 1. Redis Data Types & Common Commands

Redis is a key-value store, but the "values" can be complex data structures.

### 🚩 Strings (Simple Key-Value)
The most basic type. Used for session tokens, simple flags, or cached objects.
- `SET key value` $\rightarrow$ Sets the value of a key.
- `GET key` $\rightarrow$ Gets the value of a key.
- `INCR key` $\rightarrow$ Increments a numeric value by 1.
- `EXPIRE key seconds` $\rightarrow$ Sets a timeout (TTL) on the key.
- `TTL key` $\rightarrow$ Returns the remaining time-to-live.

### 🗺️ Hashes (Maps)
Ideal for representing objects (e.g., a User object with multiple fields).
- `HSET user:1 name "Alice" age "30"` $\rightarrow$ Sets multiple fields in a hash.
- `HGET user:1 name` $\rightarrow$ Gets a specific field.
- `HGETALL user:1` $\rightarrow$ Returns all fields and values in the hash.
- `HDEL user:1 age` $\rightarrow$ Deletes a specific field.

### 📜 Lists (Ordered Sequences)
Collections of strings sorted by insertion order. Great for queues or recent activity feeds.
- `LPUSH list key` $\rightarrow$ Adds an element to the start (left) of the list.
- `RPUSH list key` $\rightarrow$ Adds an element to the end (right) of the list.
- `LPOP list key` $\rightarrow$ Removes and returns the first element.
- `LRANGE list 0 -1` $\rightarrow$ Returns all elements in the list.

### 📦 Sets (Unique Unordered Collections)
Collections of unique strings. Useful for tracking unique visitors or common friends.
- `SADD set key` $\rightarrow$ Adds an element to the set.
- `SMEMBERS set key` $\rightarrow$ Returns all members of the set.
- `SREM set key member` $\rightarrow$ Removes a member.
- `SINTER set1 set2` $\rightarrow$ Returns the intersection of two sets.

### 📈 Sorted Sets (Unique Ordered by Score)
Like sets, but every member has a score. Perfect for leaderboards or priority queues.
- `ZADD set score member` $\rightarrow$ Adds member with a specific score.
- `ZRANGE set 0 -1` $\rightarrow$ Returns members sorted by score (low to high).
- `ZREVRANGE set 0 -1` $\rightarrow$ Returns members sorted by score (high to low).

---

## 2. Redis in Spring Boot

In Spring Boot, we typically interact with Redis in two ways: **Declarative Caching** and **Programmatic Access**.

### A. Declarative Caching (Annotations)
This is the "hands-off" approach where Spring manages the cache.

| Annotation | Action | Use Case |
| :--- | :--- | :--- |
| `@Cacheable` | **Read-through** | Checks cache first; if missing, runs method and stores result. |
| `@CachePut` | **Write-through** | Always runs the method and updates the cache with the result. |
| `@CacheEvict` | **Invalidation** | Removes a specific entry or all entries from the cache. |

**Example Implementation:**
```java
@Cacheable(value = "users", key = "#userId")
public User getUserById(Long userId) {
    // This only runs if the user is NOT in Redis
    return userRepository.findById(userId).orElseThrow();
}

@CacheEvict(value = "users", key = "#userId")
public void deleteUser(Long userId) {
    // Removes the user from Redis so we don't serve stale data
    userRepository.deleteById(userId);
}
```

### B. Programmatic Access (`RedisTemplate`)
Used when you need fine-grained control (e.g., using Hashes, Sets, or manual TTL).

```java
@Autowired
private RedisTemplate<String, Object> redisTemplate;

public void saveCustomValue(String key, Object value) {
    // Set value with 1 hour expiration
    redisTemplate.opsForValue().set(key, value, Duration.ofHours(1));
}

public Object getCustomValue(String key) {
    return redisTemplate.opsForValue().get(key);
}
```

---

## 3. Redis Best Practices

### 🔑 Naming Conventions
Always use colons `:` to namespace your keys.
- `user:profile:123`
- `transaction:history:user_456`
- `split:group:789:members`

### ⏳ TTL (Time To Live)
**Never store data in Redis without an expiration date** unless it's absolutely permanent. This prevents the memory from filling up.
- **Short-term**: 5-15 minutes (API responses).
- **Medium-term**: 24 hours (Session data).
- **Long-term**: 7+ days (User preferences).

### ⚡ Performance Tips
- **Avoid `KEYS *`**: This command scans the entire database and can freeze a production server. Use `SCAN` instead.
- **Pipelining**: If you need to send 100 commands, send them in one batch (pipeline) to reduce network round-trips.
- **Serialization**: Use `GenericJackson2JsonRedisSerializer` to store data as JSON instead of binary, making it readable via the CLI.
