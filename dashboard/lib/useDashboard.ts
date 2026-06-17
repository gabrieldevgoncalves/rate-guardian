"use client";

import { useEffect, useState } from "react";
import type { DashboardPayload } from "./types";

const API_BASE = process.env.NEXT_PUBLIC_API_BASE ?? "http://localhost:8080/rate-guardian/api";
const INITIAL_RETRY_MS = 1_000;
const MAX_RETRY_MS = 10_000;

export function useDashboard() {
  const [data, setData] = useState<DashboardPayload | null>(null);
  const [connected, setConnected] = useState(false);

  useEffect(() => {
    let source: EventSource | null = null;
    let reconnectTimer: ReturnType<typeof setTimeout> | undefined;
    let retryDelay = INITIAL_RETRY_MS;
    let stopped = false;

    const connect = () => {
      source = new EventSource(`${API_BASE}/stream`);

      source.addEventListener("snapshot", (event) => {
        setData(JSON.parse((event as MessageEvent).data) as DashboardPayload);
        setConnected(true);
        retryDelay = INITIAL_RETRY_MS;
      });

      source.onerror = () => {
        setConnected(false);
        source?.close();
        if (!stopped) {
          reconnectTimer = setTimeout(connect, retryDelay);
          retryDelay = Math.min(retryDelay * 2, MAX_RETRY_MS);
        }
      };
    };

    connect();

    return () => {
      stopped = true;
      clearTimeout(reconnectTimer);
      source?.close();
    };
  }, []);

  return { data, connected };
}
