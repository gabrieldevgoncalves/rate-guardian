export type CircuitState = "CLOSED" | "OPEN" | "HALF_OPEN";

export interface CircuitSnapshot {
  name: string;
  state: CircuitState;
  calls: number;
  failures: number;
  failureRate: number;
  failureRateThreshold: number;
  openedAt: number;
}

export interface KeyCount {
  key: string;
  count: number;
}

export interface RateLimitOverview {
  allowed: number;
  blocked: number;
  topBlocked: KeyCount[];
}

export interface DashboardPayload {
  circuits: CircuitSnapshot[];
  rateLimits: RateLimitOverview;
  timestamp: number;
}
