# FlowGuard - Token Bucket Rate Limiting System

[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://www.oracle.com/java/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A **production-quality rate limiting system** implemented in pure Java using the **Token Bucket algorithm**. Designed for systems interviews and demonstrating deep understanding of algorithms, data structures, and system design principles.

## 🎯 Overview

FlowGuard provides **O(1) per-request rate limiting** with burst traffic support, time-based token refill, and automatic eviction of inactive users. Built from scratch without external dependencies to demonstrate core computer science fundamentals.

### Key Features

- ⚡ **O(1) Time Complexity** - Constant-time operations per request via HashMap-based design
- 🚀 **Burst Traffic Support** - Users can consume up to capacity tokens instantly
- ⏱️ **Time-Based Refill** - Tokens accumulate over time even when users are idle
- 🧹 **Automatic Eviction** - TTL-based cleanup prevents memory leaks
- 🎯 **Per-User Rate Limits** - Independent rate limiting with custom limits per user
- 🔒 **Edge Case Handling** - Clock skew, system sleep, precision issues handled
- 📊 **Zero Dependencies** - Pure Java implementation (no Spring, no frameworks)

## 🧠 Algorithm: Token Bucket

The Token Bucket algorithm maintains a bucket of tokens for each user:

1. **Initial State**: Each user starts with a full bucket (capacity tokens)
2. **Request Arrives**: 
   - Calculate elapsed time since last refill
   - Refill tokens: `tokens = min(capacity, tokens + (elapsed_time * refill_rate))`
   - If `tokens >= 1`: consume 1 token → **ALLOW**
   - Else: **REJECT**
3. **Continuous Refill**: Tokens accumulate over time even when user is idle

### Why Token Bucket?

| Algorithm | Time Complexity | Space Complexity | Burst Support |
|-----------|----------------|------------------|---------------|
| **Fixed Window** | O(1) | O(1) | ❌ No |
| **Sliding Window** | O(1) | O(n) | ❌ No |
| **Token Bucket** | ✅ **O(1)** | ✅ **O(1)** | ✅ **Yes** |

**Decision**: Token Bucket provides optimal tradeoff with O(1) operations, O(1) space, and natural burst handling.

## 📊 Architecture

```
┌─────────────────┐
│   RateLimiter   │
│                 │
│  ┌───────────┐  │
│  │ HashMap   │  │
│  │ userId →  │  │
│  │ UserBucket│  │
│  └───────────┘  │
└─────────────────┘
         │
         │ contains
         ▼
┌─────────────────┐
│   UserBucket    │
│                 │
│ • tokens        │
│ • lastRefill    │
│ • capacity      │
│ • refillRate    │
└─────────────────┘
```

### Data Structures

**Per-User State** (`UserBucket`):
```java
class UserBucket {
    double tokens;           // Current token count (fractional allowed)
    long lastRefillTimeMs;  // Last refill timestamp (milliseconds)
    long lastAccessTimeMs;  // Last access time (for eviction)
    int capacity;           // Maximum tokens (immutable)
    double refillRate;      // Tokens per second (immutable)
}
```

**Global State** (`RateLimiter`):
```java
class RateLimiter {
    Map<String, UserBucket> userBuckets;  // userId → UserBucket
    long evictionTTLMs;                   // TTL for inactive users
}
```

### Complexity Analysis

| Operation | Time Complexity | Space Complexity |
|-----------|----------------|------------------|
| `allowRequest(userId)` | **O(1)** average | O(1) per user |
| `refillTokens()` | **O(1)** | O(1) |
| Eviction cleanup | O(U) | O(1) |
| **Overall** | **O(1) per request** | **O(U) total** |

Where U = number of active users.

**O(1) Guarantee**:
- HashMap lookup: O(1) average case
- Token refill: O(1) - single arithmetic calculation
- Token consumption: O(1) - single subtraction
- No iteration over request history

## 🚀 Quick Start

### Prerequisites
- Java 8 or higher
- No external dependencies required

### Build & Run

```bash
# Compile
javac -d out src/main/java/com/flowguard/*.java

# Run demo
java -cp out com.flowguard.FlowGuardDemo
```

### Usage Example

```java
// Create rate limiter: capacity=5, refillRate=2 tokens/sec, TTL=1 hour
RateLimiter limiter = new RateLimiter(5, 2.0, 3600_000);

// Check if request is allowed
if (limiter.allowRequest("user123")) {
    // Process request
    System.out.println("Request allowed");
} else {
    // Rate limited
    System.out.println("Request rejected - rate limit exceeded");
}

// Custom rate limits per user
boolean allowed = limiter.allowRequest("premium_user", 10, 5.0);
// capacity=10, refillRate=5 tokens/sec

// Monitoring
double tokens = limiter.getTokenCount("user123");
int activeUsers = limiter.getActiveUserCount();
```

## 🧪 Demo Scenarios

The included demo (`FlowGuardDemo.java`) simulates:

1. **Burst Traffic**: 10 rapid requests with capacity=5
   - First 5 requests: ALLOWED
   - Next 5 requests: REJECTED (until refill)

2. **Multiple Users**: Different rate limits per user
   - Independent buckets per user
   - Custom limits supported

3. **Idle User**: User returning after 3 seconds
   - Tokens refill to capacity (capped)
   - User can burst immediately

4. **Sustained Rate**: Requests matching refill rate
   - All requests allowed when rate matches refill

## 🔍 Edge Cases Handled

| Edge Case | Handling Strategy |
|-----------|------------------|
| **Burst traffic** | Natural handling via capacity limit |
| **Idle users** | Tokens refill to capacity (capped) |
| **Clock skew backward** | Reset last refill time |
| **Clock skew forward** | Cap elapsed time to reasonable maximum (1 hour) |
| **Inactive users** | TTL-based eviction (lazy + periodic) |
| **Fractional refill rates** | Double precision, single calculation from absolute time |
| **Invalid configuration** | Constructor validation with exceptions |
| **Null/empty user ID** | Input validation |

## 🎓 Design Decisions

### 1. Lazy Refill
- **Approach**: Tokens refilled only when `allowRequest()` is called
- **Pros**: No background threads, simpler implementation
- **Tradeoff**: First request after idle triggers calculation

### 2. Fractional Tokens
- **Approach**: Stored as `double` to allow sub-1 token/second rates
- **Pros**: Accurate time-based refill, handles edge cases
- **Tradeoff**: Slight precision concerns (acceptable for rate limiting)

### 3. Per-User Buckets
- **Approach**: Independent rate limits per user via HashMap
- **Pros**: O(1) lookup, isolation between users
- **Tradeoff**: Memory grows with users (mitigated by eviction)

### 4. TTL-Based Eviction
- **Approach**: Lazy eviction on access + periodic cleanup
- **Pros**: Memory efficient, no background threads
- **Tradeoff**: Periodic cleanup is O(U) (acceptable if infrequent)

## ⚠️ Limitations & Future Improvements

### Current Limitations
- Single-threaded (not thread-safe - documented for future enhancement)
- In-memory only (no persistence)
- Single JVM instance (no distributed support)

### Future Enhancements
- **Thread Safety**: ConcurrentHashMap + AtomicReference
- **Distributed Rate Limiting**: Redis-based with consistent hashing
- **Persistence**: Database-backed state management
- **Advanced Features**: IP/endpoint-based limiting, metrics, monitoring hooks

## 📁 Project Structure

```
FlowGuard/
├── src/main/java/com/flowguard/
│   ├── UserBucket.java          # Per-user token bucket (O(1) operations)
│   ├── RateLimiter.java         # Main rate limiter class
│   └── FlowGuardDemo.java       # CLI demo with 4 scenarios
└── README.md                     # This file
```

## 🎯 Interview Discussion Points

### Algorithm Understanding
- **Q**: Why Token Bucket over Sliding Window?
- **A**: O(1) operations vs. O(n) space, natural burst support

### Complexity Analysis
- **Q**: How do you guarantee O(1) per request?
- **A**: HashMap lookup + single arithmetic calculation, no loops

### Edge Cases
- **Q**: What happens if a user is idle for 1 hour?
- **A**: Tokens refill to capacity (capped), user can burst immediately

### Scalability
- **Q**: How would you make this distributed?
- **A**: Redis-based implementation with consistent hashing, distributed locks

### Thread Safety
- **Q**: How would you add thread safety?
- **A**: ConcurrentHashMap + AtomicReference, or synchronized blocks with read-write locks

## 🛠️ Technologies

- **Language**: Java (pure Java, no frameworks)
- **Algorithm**: Token Bucket
- **Data Structures**: HashMap, custom UserBucket class
- **Time Complexity**: O(1) per request
- **Space Complexity**: O(U) where U = active users

## 📝 License

This project is for educational and interview preparation purposes.

---

**Built with ❤️ for systems interviews**

*Demonstrating deep understanding of algorithms, data structures, and system design principles.*
