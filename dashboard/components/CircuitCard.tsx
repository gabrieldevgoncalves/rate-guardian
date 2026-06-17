import type { CircuitSnapshot, CircuitState } from "@/lib/types";

const STATE_STYLES: Record<CircuitState, { badge: string; ring: string; label: string }> = {
  CLOSED: { badge: "bg-emerald-500/15 text-emerald-400", ring: "border-emerald-500/40", label: "CLOSED" },
  OPEN: { badge: "bg-red-500/15 text-red-400", ring: "border-red-500/50", label: "OPEN" },
  HALF_OPEN: { badge: "bg-amber-500/15 text-amber-400", ring: "border-amber-500/40", label: "HALF-OPEN" },
};

function formatOpenedAt(openedAt: number): string {
  if (!openedAt) {
    return "—";
  }
  return new Date(openedAt).toLocaleTimeString();
}

export function CircuitCard({ circuit }: { circuit: CircuitSnapshot }) {
  const style = STATE_STYLES[circuit.state];

  return (
    <div className={`rounded-xl border ${style.ring} bg-white/5 p-5 shadow-lg`}>
      <div className="flex items-center justify-between">
        <h3 className="font-mono text-lg font-semibold text-gray-100">{circuit.name}</h3>
        <span className={`rounded-full px-3 py-1 text-xs font-bold ${style.badge}`}>{style.label}</span>
      </div>

      <div className="mt-4 grid grid-cols-3 gap-3 text-sm">
        <Metric label="Failure rate" value={`${circuit.failureRate.toFixed(0)}%`} />
        <Metric label="Calls" value={String(circuit.calls)} />
        <Metric label="Failures" value={String(circuit.failures)} />
      </div>

      <div className="mt-4 h-2 w-full overflow-hidden rounded-full bg-white/10">
        <div
          className={circuit.failureRate >= circuit.failureRateThreshold ? "h-full bg-red-500" : "h-full bg-emerald-500"}
          style={{ width: `${Math.min(100, circuit.failureRate)}%` }}
        />
      </div>

      <p className="mt-3 text-xs text-gray-500">Opened at {formatOpenedAt(circuit.openedAt)}</p>
    </div>
  );
}

function Metric({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <p className="text-xs uppercase tracking-wide text-gray-500">{label}</p>
      <p className="mt-1 text-xl font-semibold text-gray-100">{value}</p>
    </div>
  );
}
