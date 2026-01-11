package com.flowguard;

/**
 * Represents a token bucket for a single user.
 * 
 * The bucket maintains:
 * - Current token count (can be fractional)
 * - Last refill timestamp
 * - Capacity (max tokens)
 * - Refill rate (tokens per second)
 * 
 * Time Complexity: O(1) for all operations
 * Space Complexity: O(1) per user
 */
public class UserBucket {
    private double tokens;
    private long lastRefillTimeMs;
    private final int capacity;
    private final double refillRate;
    private long lastAccessTimeMs;
    
    /**
     * Creates a new user bucket.
     * 
     * @param capacity Maximum number of tokens (must be > 0)
     * @param refillRate Tokens per second (must be > 0)
     * @param currentTimeMs Current system time in milliseconds
     */
    public UserBucket(int capacity, double refillRate, long currentTimeMs) {
        if (capacity <= 0 || refillRate <= 0) {
            throw new IllegalArgumentException(
                "Capacity and refill rate must be positive. Got capacity=" + 
                capacity + ", refillRate=" + refillRate
            );
        }
        
        this.capacity = capacity;
        this.refillRate = refillRate;
        this.tokens = capacity; // Start with full bucket
        this.lastRefillTimeMs = currentTimeMs;
        this.lastAccessTimeMs = currentTimeMs;
    }
    
    /**
     * Refills tokens based on elapsed time since last refill.
     * Tokens are capped at capacity.
     * 
     * @param currentTimeMs Current system time in milliseconds
     */
    public void refillTokens(long currentTimeMs) {
        // Handle clock skew: if time moved backward, reset
        if (currentTimeMs < lastRefillTimeMs) {
            lastRefillTimeMs = currentTimeMs;
            return;
        }
        
        long elapsedMs = currentTimeMs - lastRefillTimeMs;
        
        // Cap unreasonably large time jumps (e.g., system sleep)
        // Prevents token overflow from very long idle periods
        long MAX_REASONABLE_ELAPSED_MS = 3600_000; // 1 hour
        if (elapsedMs > MAX_REASONABLE_ELAPSED_MS) {
            elapsedMs = MAX_REASONABLE_ELAPSED_MS;
        }
        
        // Calculate tokens to add: (elapsed seconds) * (tokens per second)
        double tokensToAdd = (elapsedMs / 1000.0) * refillRate;
        
        // Refill and cap at capacity
        tokens = Math.min(capacity, tokens + tokensToAdd);
        
        // Update refill timestamp
        lastRefillTimeMs = currentTimeMs;
    }
    
    /**
     * Attempts to consume one token.
     * 
     * @return true if token was consumed (request allowed), false otherwise
     */
    public boolean consumeToken() {
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;
        }
        return false;
    }
    
    /**
     * Checks if a request can be allowed and consumes token if available.
     * This is the main method called for rate limiting.
     * 
     * @param currentTimeMs Current system time in milliseconds
     * @return true if request is allowed, false if rate limited
     */
    public boolean allowRequest(long currentTimeMs) {
        lastAccessTimeMs = currentTimeMs;
        refillTokens(currentTimeMs);
        return consumeToken();
    }
    
    /**
     * Gets current token count (for debugging/monitoring).
     */
    public double getTokens() {
        return tokens;
    }
    
    /**
     * Gets last access time (for eviction logic).
     */
    public long getLastAccessTimeMs() {
        return lastAccessTimeMs;
    }
    
    /**
     * Gets capacity (for debugging).
     */
    public int getCapacity() {
        return capacity;
    }
    
    /**
     * Gets refill rate (for debugging).
     */
    public double getRefillRate() {
        return refillRate;
    }
}

