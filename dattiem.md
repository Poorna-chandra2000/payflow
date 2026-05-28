# Java Date and Time Guide

This document provides a comprehensive guide to handling dates and times in Java, focusing on the `java.time` package introduced in Java 8, and how to use these types for filtering records in a Spring Data JPA environment.

## 1. Core Date-Time Classes

### LocalDate
Represents a date without a time-zone (e.g., 2026-05-28).
- **Usage**: Birthdays, anniversary dates, or any date where time is irrelevant.
- **Syntax**: `LocalDate.now()`, `LocalDate.of(year, month, day)`

### LocalTime
Represents a time without a date or time-zone (e.g., 14:30:00).
- **Usage**: Daily alarms, business hours.
- **Syntax**: `LocalTime.now()`, `LocalTime.of(hour, minute, second)`

### LocalDateTime
Represents both date and time without a time-zone (e.g., 2026-05-28T14:30:00).
- **Usage**: Appointment scheduling, log entries within a single time-zone.
- **Syntax**: `LocalDateTime.now()`, `LocalDateTime.of(year, month, day, hour, minute)`

### ZonedDateTime
A complete representation of a date and time, including the time-zone (e.g., 2026-05-28T14:30:00+05:30[Asia/Kolkata]).
- **Usage**: Global applications, flight schedules across different zones.
- **Syntax**: `ZonedDateTime.now(ZoneId.of("UTC"))`

---

## 2. Deep Dive: The `Instant` Class

`Instant` is one of the most important classes for backend development and database persistence. It represents a single point on the timeline in **UTC (Universal Coordinated Time)**.

### Why use `Instant`?
- **Database Standard**: Most databases store timestamps in UTC. `Instant` maps perfectly to `TIMESTAMP WITH TIME ZONE` or `BIGINT` (milliseconds).
- **Precision**: It tracks time to nanosecond precision.
- **Consistency**: It avoids bugs caused by server time-zone differences.

### Basic Syntax
```java
// Get current UTC timestamp
Instant now = Instant.now(); 

// Create an Instant from a specific timestamp (Epoch Milli)
Instant fromMillis = Instant.ofEpochMilli(1716885000000L);

// Convert LocalDateTime to Instant (requires a zone)
Instant fromLocalDateTime = LocalDateTime.now()
    .atZone(ZoneId.systemDefault())
    .toInstant();
```

---

## 3. Formatting and Parsing

Use `DateTimeFormatter` to convert date objects to human-readable strings and vice versa.

```java
DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

// Formatting (Object -> String)
String text = LocalDateTime.now().format(formatter);

// Parsing (String -> Object)
LocalDateTime date = LocalDateTime.parse("2026-05-28 10:00:00", formatter);
```

---

## 4. Filtering Records using Date-Time

In Spring Data JPA, you can filter records based on date-time fields (like `createdAt` or `transactionDate`) using several strategies.

### A. Query Methods (Derived Queries)
Spring Data JPA allows you to create filters simply by naming your repository methods.

```java
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    
    // 1. Filter records created AFTER a specific time
    List<Transaction> findByCreatedAtAfter(Instant startTime);

    // 2. Filter records created BEFORE a specific time
    List<Transaction> findByCreatedAtBefore(Instant endTime);

    // 3. Filter records BETWEEN two time points (Most Common)
    List<Transaction> findByCreatedAtBetween(Instant start, Instant end);
}
```

### B. Custom Queries with `@Query` (JPQL)
For more complex logic, use the `@Query` annotation.

```java
@Query("SELECT t FROM Transaction t WHERE t.createdAt >= :start AND t.createdAt <= :end")
List<Transaction> findTransactionsInDateRange(@Param("start") Instant start, @Param("end") Instant end);
```

### C. Common Filtering Use Cases

#### Get records for "Today"
To get records for the current day, you must calculate the start and end of the day in UTC.
```java
LocalDate today = LocalDate.now(ZoneOffset.UTC);
Instant startOfDay = today.atStartOfDay().toInstant(ZoneOffset.UTC);
Instant endOfDay = today.atTime(LocalTime.MAX).toInstant(ZoneOffset.UTC);

List<Transaction> todayTransactions = repository.findByCreatedAtBetween(startOfDay, endOfDay);
```

#### Get records for the "Last 30 Days"
```java
Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
List<Transaction> recentTransactions = repository.findByCreatedAtAfter(thirtyDaysAgo);
```

## Summary Checklist
- Use `LocalDate` for dates.
- Use `LocalDateTime` for local time.
- **ALWAYS use `Instant` for database timestamps.**
- Use `findBy...Between` in repositories for range filtering.
- Always handle time-zones explicitly using `ZoneOffset.UTC` or `ZoneId`.
