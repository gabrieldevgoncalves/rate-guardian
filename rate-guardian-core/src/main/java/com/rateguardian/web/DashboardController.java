package com.rateguardian.web;

import java.util.List;

import com.rateguardian.circuitbreaker.CircuitSnapshot;
import com.rateguardian.ratelimit.RateLimitOverview;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${rate-guardian.dashboard.base-path:/rate-guardian/api}")
public class DashboardController {

    private final DashboardSnapshotService snapshots;

    public DashboardController(DashboardSnapshotService snapshots) {
        this.snapshots = snapshots;
    }

    @GetMapping("/circuits")
    public List<CircuitSnapshot> circuits() {
        return snapshots.current().circuits();
    }

    @GetMapping("/rate-limits")
    public RateLimitOverview rateLimits() {
        return snapshots.current().rateLimits();
    }

    @GetMapping("/snapshot")
    public DashboardPayload snapshot() {
        return snapshots.current();
    }
}
