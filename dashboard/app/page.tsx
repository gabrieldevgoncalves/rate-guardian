"use client";

import { CircuitCard } from "@/components/CircuitCard";
import { RateLimitPanel } from "@/components/RateLimitPanel";
import { SummaryBar } from "@/components/SummaryBar";
import { useDashboard } from "@/lib/useDashboard";

export default function Home() {
  const { data, connected } = useDashboard();

  return (
    <main className="mx-auto max-w-6xl px-6 py-10">
      <header className="flex items-start justify-between">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">rate-guardian</h1>
            <span
              className={`flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-semibold ${
                connected
                  ? "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200"
                  : "bg-slate-100 text-slate-500 ring-1 ring-slate-200"
              }`}
            >
              <span
                className={`h-1.5 w-1.5 rounded-full ${
                  connected ? "bg-emerald-500 animate-pulse" : "bg-slate-400"
                }`}
              />
              {connected ? "Live" : "Connecting…"}
            </span>
          </div>
          <p className="mt-1 text-sm text-slate-500">
            Distributed rate limiter &amp; circuit breaker — real-time state via SSE
          </p>
        </div>
      </header>

      {data === null ? (
        <div className="mt-24 flex flex-col items-center gap-3 text-center">
          <div className="h-8 w-8 animate-spin rounded-full border-2 border-slate-200 border-t-slate-500" />
          <p className="text-sm text-slate-400">Waiting for first snapshot…</p>
        </div>
      ) : (
        <>
          <SummaryBar data={data} connected={connected} />

          <div className="mt-6 grid gap-6 lg:grid-cols-3">
            <section className="lg:col-span-2">
              <div className="mb-3 flex items-center justify-between">
                <h2 className="text-xs font-semibold uppercase tracking-widest text-slate-400">
                  Circuits
                </h2>
                <span className="text-xs text-slate-400">
                  {data.circuits.length} registered
                </span>
              </div>
              {data.circuits.length === 0 ? (
                <div className="flex h-32 items-center justify-center rounded-xl border border-dashed border-slate-200 text-sm text-slate-400">
                  No circuits registered yet — annotate a method with @CircuitProtected
                </div>
              ) : (
                <div className="grid gap-4 sm:grid-cols-2">
                  {data.circuits.map((circuit) => (
                    <CircuitCard key={circuit.name} circuit={circuit} />
                  ))}
                </div>
              )}
            </section>

            <section>
              <h2 className="mb-3 text-xs font-semibold uppercase tracking-widest text-slate-400">
                Throughput
              </h2>
              <RateLimitPanel overview={data.rateLimits} />
            </section>
          </div>

          <footer className="mt-8 flex items-center justify-between border-t border-slate-200 pt-4 text-xs text-slate-400">
            <span>Last snapshot: {new Date(data.timestamp).toLocaleTimeString()}</span>
            <span>Redis-backed · Java 25 · Spring Boot 4</span>
          </footer>
        </>
      )}
    </main>
  );
}
