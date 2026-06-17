package com.rateguardian.demo;

import java.time.Instant;
import java.util.Map;

import com.rateguardian.annotation.RateLimited;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DemoController {

    private final FlakyDownstream downstream;

    public DemoController(FlakyDownstream downstream) {
        this.downstream = downstream;
    }

    @GetMapping("/limited")
    @RateLimited(key = "#request.remoteAddr", limit = 5, windowMillis = 10000)
    public Map<String, Object> limited() {
        return Map.of("status", "ok", "at", Instant.now().toString());
    }

    @GetMapping("/user-limited")
    @RateLimited(key = "#userId", limit = 3, windowMillis = 10000)
    public Map<String, Object> userLimited(@RequestParam String userId) {
        return Map.of("status", "ok", "user", userId);
    }

    @GetMapping("/downstream")
    public Map<String, Object> downstream() {
        return Map.of("result", downstream.call());
    }

    @PostMapping("/downstream/failing")
    public Map<String, Object> setFailing(@RequestParam boolean value) {
        downstream.setFailing(value);
        return Map.of("failing", value);
    }

    @GetMapping("/bench/unguarded")
    public Map<String, Object> benchUnguarded() {
        return Map.of("status", "ok");
    }

    @GetMapping("/bench/guarded")
    @RateLimited(key = "'bench'", limit = 1_000_000_000, windowMillis = 1000)
    public Map<String, Object> benchGuarded() {
        return Map.of("status", "ok");
    }
}
