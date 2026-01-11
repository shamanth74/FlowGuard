package com.flowguard;

/**
 * CLI Demo for FlowGuard Rate Limiting System.
 * 
 * Simulates multiple users making requests with burst traffic patterns.
 * Demonstrates:
 * - Burst traffic handling
 * - Token refill over time
 * - Multiple users with different rate limits
 * - Rate limiting decisions (ALLOWED/REJECTED)
 */
public class FlowGuardDemo {
    
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("FlowGuard - Token Bucket Rate Limiter");
        System.out.println("========================================\n");
        
        // Demo 1: Single user with burst traffic
        demoBurstTraffic();
        
        // Demo 2: Multiple users with different limits
        demoMultipleUsers();
        
        // Demo 3: Idle user returning after time
        demoIdleUser();
        
        // Demo 4: Sustained rate limiting
        demoSustainedRate();
    }
    
    /**
     * Demo 1: Burst traffic handling
     * User with capacity=5, refillRate=2 tokens/sec
     * Makes 10 requests rapidly
     */
    private static void demoBurstTraffic() {
        System.out.println("--- Demo 1: Burst Traffic ---");
        System.out.println("User: alice, Capacity: 5, Refill Rate: 2 tokens/sec");
        System.out.println("Making 10 rapid requests:\n");
        
        RateLimiter limiter = new RateLimiter(5, 2.0, 3600_000); // 1 hour TTL
        
        for (int i = 1; i <= 10; i++) {
            boolean allowed = limiter.allowRequest("alice");
            double tokens = limiter.getTokenCount("alice");
            System.out.printf("Request %2d: %s (tokens: %.2f)\n", 
                i, allowed ? "ALLOWED " : "REJECTED", tokens);
            
            // Small delay to show refill (50ms between requests)
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        System.out.println("\nWaiting 1 second for token refill...\n");
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        boolean allowed = limiter.allowRequest("alice");
        double tokens = limiter.getTokenCount("alice");
        System.out.printf("Request after 1s: %s (tokens: %.2f)\n\n", 
            allowed ? "ALLOWED " : "REJECTED", tokens);
    }
    
    /**
     * Demo 2: Multiple users with different rate limits
     */
    private static void demoMultipleUsers() {
        System.out.println("--- Demo 2: Multiple Users ---");
        System.out.println("User 'bob': Capacity 3, Refill 1 token/sec");
        System.out.println("User 'charlie': Capacity 10, Refill 5 tokens/sec\n");
        
        RateLimiter limiter = new RateLimiter(3, 1.0, 3600_000);
        
        // Bob makes requests
        System.out.println("Bob's requests:");
        for (int i = 1; i <= 5; i++) {
            boolean allowed = limiter.allowRequest("bob");
            System.out.printf("  Request %d: %s\n", i, allowed ? "ALLOWED" : "REJECTED");
        }
        
        // Charlie with custom limits
        System.out.println("\nCharlie's requests (custom limits: 10 capacity, 5 tokens/sec):");
        for (int i = 1; i <= 12; i++) {
            boolean allowed = limiter.allowRequest("charlie", 10, 5.0);
            double tokens = limiter.getTokenCount("charlie");
            System.out.printf("  Request %2d: %s (tokens: %.2f)\n", 
                i, allowed ? "ALLOWED " : "REJECTED", tokens);
        }
        
        System.out.println();
    }
    
    /**
     * Demo 3: Idle user returning after long time
     * User inactive for 3 seconds, then makes request
     */
    private static void demoIdleUser() {
        System.out.println("--- Demo 3: Idle User Returning ---");
        System.out.println("User: dave, Capacity: 5, Refill Rate: 2 tokens/sec");
        System.out.println("Making initial request, then waiting 3 seconds...\n");
        
        RateLimiter limiter = new RateLimiter(5, 2.0, 3600_000);
        
        // Initial request
        boolean allowed1 = limiter.allowRequest("dave");
        double tokens1 = limiter.getTokenCount("dave");
        System.out.printf("Initial request: %s (tokens: %.2f)\n", 
            allowed1 ? "ALLOWED " : "REJECTED", tokens1);
        
        // Wait 3 seconds (should refill 6 tokens, capped at 5)
        System.out.println("Waiting 3 seconds for token refill...");
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Request after idle period
        boolean allowed2 = limiter.allowRequest("dave");
        double tokens2 = limiter.getTokenCount("dave");
        System.out.printf("Request after 3s: %s (tokens: %.2f)\n", 
            allowed2 ? "ALLOWED " : "REJECTED", tokens2);
        System.out.println("(Expected: tokens should be ~4.0, capped at capacity)\n");
    }
    
    /**
     * Demo 4: Sustained rate limiting
     * User makes requests at exactly the refill rate
     */
    private static void demoSustainedRate() {
        System.out.println("--- Demo 4: Sustained Rate Limiting ---");
        System.out.println("User: eve, Capacity: 10, Refill Rate: 2 tokens/sec");
        System.out.println("Making requests at 2 requests/second (matching refill rate)\n");
        
        RateLimiter limiter = new RateLimiter(10, 2.0, 3600_000);
        
        // Make requests at exactly 2 per second (500ms apart)
        for (int i = 1; i <= 10; i++) {
            boolean allowed = limiter.allowRequest("eve");
            double tokens = limiter.getTokenCount("eve");
            System.out.printf("Request %2d: %s (tokens: %.2f)\n", 
                i, allowed ? "ALLOWED " : "REJECTED", tokens);
            
            try {
                Thread.sleep(500); // 500ms = 2 requests per second
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        System.out.println("\n(Expected: All requests allowed, tokens stay near capacity)\n");
    }
}

