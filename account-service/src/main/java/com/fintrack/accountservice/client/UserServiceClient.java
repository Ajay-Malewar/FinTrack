package com.fintrack.accountservice.client;

import com.fintrack.accountservice.dto.AccountDtos.UserInfo;
import com.fintrack.accountservice.dto.AccountDtos.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * CONCEPT: Feign Client — declarative HTTP client
 *
 * Without Feign, you'd write this manually:
 *   RestTemplate rt = new RestTemplate();
 *   rt.getForObject("http://user-service/api/users/internal?email=" + email, UserInfo.class);
 *
 * With Feign, you just declare an interface — Spring generates the HTTP call.
 * Eureka resolves "user-service" to the actual running instance automatically.
 *
 * name = "user-service" must match spring.application.name in user-service!
 * fallback = UserServiceFallback.class — what to return if user-service is DOWN
 */
@FeignClient(name = "user-service", fallback = UserServiceClient.UserServiceFallback.class)
public interface UserServiceClient {

    @GetMapping("/api/users/internal")
    ApiResponse<UserInfo> getUserByEmail(@RequestParam String email);

    /**
     * CONCEPT: Circuit Breaker Fallback
     *
     * If User Service is down or times out:
     * - Without fallback: Account Service also crashes (cascading failure)
     * - With fallback: Account Service returns partial data gracefully
     *
     * This is the Resilience4j circuit breaker pattern in action.
     */
    @Component
    class UserServiceFallback implements UserServiceClient {
        @Override
        public ApiResponse<UserInfo> getUserByEmail(String email) {
            // Return a placeholder — Account Service keeps working even without User Service
            return ApiResponse.success("fallback", new UserInfo(null, "Unknown", "User", email));
        }
    }
}
