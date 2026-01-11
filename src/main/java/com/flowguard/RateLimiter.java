package com.flowguard;

import java.util.HashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.Map.Entry;

/**
 * Token Bucket Rate Limiter implementation.
 * 
 * Provides O(1) per-request rate limiting using the Token Bucket algorithm.
 * 
 * Features:
 * - Per-user rate limiting
 * - Burst traffic support
 * - Automatic token refill over time
 * - Inactive user eviction
 * 
 * Time Complexity:
 * - allowRequest(): O(1) average case
 * - evictInactiveUsers(): O(U) where U = number of users
 * 
 * Space Complexity: O(U) where U = number of active users
 */
public class RateLimiter {
    private final Map<String, UserBucket> userBuckets;
    private final int defaultCapacity;
    private final double defaultRefillRate;
    private final long evictionTTLMs;
    private long lastEvictionTimeMs;
    private static final long CLEANUP_INTERVAL_MS = 300_000; // 5 minutes
    
    /**
     * Creates a rate limiter with default capacity and refill rate for all users.
     * 
     * @param defaultCapacity Maximum tokens per user
     * @param defaultRefillRate Tokens per second per user
     * @param evictionTTLMs Time-to-live for inactive users (milliseconds)
     */
    public RateLimiter(int defaultCapacity, double defaultRefillRate, long evictionTTLMs) {
        if (defaultCapacity <= 0 || defaultRefillRate <= 0 || evictionTTLMs <= 0) {
            throw new IllegalArgumentException(
                "All parameters must be positive. Got capacity=" + defaultCapacity +
                ", refillRate=" + defaultRefillRate + ", evictionTTLMs=" + evictionTTLMs
            );
        }
        
        this.userBuckets = new HashMap<>();
        this.defaultCapacity = defaultCapacity;
        this.defaultRefillRate = defaultRefillRate;
        this.evictionTTLMs = evictionTTLMs;
        this.lastEvictionTimeMs = System.currentTimeMillis();
    }
    
    /**
     * Checks if a request from the given user should be allowed.
     * 
     * This method:
     * 1. Gets or creates the user's bucket
     * 2. Refills tokens based on elapsed time
     * 3. Consumes one token if available
     * 4. Returns true if allowed, false if rate limited
     * 
     * @param userId Unique identifier for the user
     * @return true if request is allowed, false if rate limited
     */
    public boolean allowRequest(String userId) {
        if (userId == null || userId.isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
        
        long currentTimeMs = System.currentTimeMillis();
        
        // Lazy eviction: check if user's bucket is stale
        UserBucket bucket = userBuckets.get(userId);
        if (bucket != null) {
            long lastAccess = bucket.getLastAccessTimeMs();
            if (currentTimeMs - lastAccess > evictionTTLMs) {
                // User inactive too long, remove and treat as new user
                userBuckets.remove(userId);
                bucket = null;
            }
        }
        
        // Create bucket if user is new or was evicted
        if (bucket == null) {
            bucket = new UserBucket(defaultCapacity, defaultRefillRate, currentTimeMs);
            userBuckets.put(userId, bucket);
        }
        
        // Periodic cleanup of inactive users
        if (currentTimeMs - lastEvictionTimeMs > CLEANUP_INTERVAL_MS) {
            evictInactiveUsers(currentTimeMs);
            lastEvictionTimeMs = currentTimeMs;
        }
        
        // Check rate limit
        return bucket.allowRequest(currentTimeMs);
    }
    
    /**
     * Checks if a request should be allowed for a user with custom rate limits.
     * 
     * @param userId Unique identifier for the user
     * @param capacity Custom capacity for this user
     * @param refillRate Custom refill rate for this user (tokens per second)
     * @return true if request is allowed, false if rate limited
     */
    public boolean allowRequest(String userId, int capacity, double refillRate) {
        if (userId == null || userId.isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
        
        long currentTimeMs = System.currentTimeMillis();
        
        // Get or create bucket with custom limits
        UserBucket bucket = userBuckets.get(userId);
        if (bucket == null) {
            bucket = new UserBucket(capacity, refillRate, currentTimeMs);
            userBuckets.put(userId, bucket);
        }
        
        // Periodic cleanup
        if (currentTimeMs - lastEvictionTimeMs > CLEANUP_INTERVAL_MS) {
            evictInactiveUsers(currentTimeMs);
            lastEvictionTimeMs = currentTimeMs;
        }
        
        return bucket.allowRequest(currentTimeMs);
    }
    
    /**
     * Removes inactive users from the map.
     * 
     * Time Complexity: O(U) where U = number of users
     * This is acceptable because cleanup runs infrequently (every 5 minutes).
     * 
     * @param currentTimeMs Current system time in milliseconds
     */
    private void evictInactiveUsers(long currentTimeMs) {
        Iterator<Entry<String, UserBucket>> iterator = userBuckets.entrySet().iterator();
        while (iterator.hasNext()) {
            Entry<String, UserBucket> entry = iterator.next();
            UserBucket bucket = entry.getValue();
            if (currentTimeMs - bucket.getLastAccessTimeMs() > evictionTTLMs) {
                iterator.remove();
            }
        }
    }
    
    /**
     * Gets the current token count for a user (for debugging/monitoring).
     * 
     * @param userId User identifier
     * @return Current token count, or -1 if user doesn't exist
     */
    public double getTokenCount(String userId) {
        UserBucket bucket = userBuckets.get(userId);
        return bucket != null ? bucket.getTokens() : -1;
    }
    
    /**
     * Gets the number of active users (for monitoring).
     */
    public int getActiveUserCount() {
        return userBuckets.size();
    }
    
    /**
     * Manually removes a user's bucket (for testing/cleanup).
     */
    public void removeUser(String userId) {
        userBuckets.remove(userId);
    }
}

