"use client";

import { CircuitCard } from "@/components/CircuitCard";
import { RateLimitPanel } from "@/components/RateLimitPanel";
import { useDashboard } from "@/lib/useDashboard";

export default function Home() {
  const { data, connected } = useDashboard();

  return (
    <main className="mx-auto max-w-6xl px-6 py-10">
      <header className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight text-gray-100">rate-guardian</h1>
          <p className="mt-1 text-sm text-gray-500">Distributed rate limiter and circuit breaker — live state</p>
        </div>
        <span
          className={`flex items-center gap-2 rounded-full px-3 py-1 text-xs font-semibold ${
            connected ? "bg-emerald-500/15 text-emerald-400" : "bg-gray-500/15 text-gray-400"
          }`}
        >
          <span className={`h-2 w-2 rounded-full ${connected ? "bg-emerald-400" : "bg-gray-500"}`} />
          {connected ? "Live" : "Connecting…"}
        </span>
      </header>

      {data === null ? (
        <p className="mt-16 text-center text-gray-600">Waiting for the first snapshot…</p>
      ) : (
        <div className="mt-8 grid gap-6 lg:grid-cols-3">
          <section className="lg:col-span-2">
            <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-gray-500">Circuits</h2>
            {data.circuits.length === 0 ? (
              <p className="text-sm text-gray-600">No circuits registered yet</p>
            ) : (
              <div className="grid gap-4 sm:grid-cols-2">
                {data.circuits.map((circuit) => (
                  <CircuitCard key={circuit.name} circuit={circuit} />
                ))}
              </div>
            )}
          </section>

          <section>
            <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-gray-500">Throughput</h2>
            <RateLimitPanel overview={data.rateLimits} />
          </section>
        </div>
      )}
    </main>
  );
}
