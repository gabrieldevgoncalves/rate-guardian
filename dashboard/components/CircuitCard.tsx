import type { CircuitSnapshot, CircuitState } from "@/lib/types";
import { formatTime } from "@/lib/format";

const STATE_CONFIG: Record<
  CircuitState,
  { badge: string; ring: string; barColor: string; labelColor: string }
> = {
  CLOSED: {
    badge: "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200",
    ring: "border-slate-200",
    barColor: "bg-emerald-500",
    labelColor: "text-emerald-700",
  },
  OPEN: {
    badge: "bg-red-50 text-red-700 ring-1 ring-red-200",
    ring: "border-red-200",
    barColor: "bg-red-500",
    labelColor: "text-red-700",
  },
  HALF_OPEN: {
    badge: "bg-amber-50 text-amber-700 ring-1 ring-amber-200",
    ring: "border-amber-200",
    barColor: "bg-amber-400",
    labelColor: "text-amber-700",
  },
};

export function CircuitCard({ circuit }: { circuit: CircuitSnapshot }) {
  const cfg = STATE_CONFIG[circuit.state];

  return (
    <div className={`rounded-xl border ${cfg.ring} bg-white p-5 shadow-sm transition-colors duration-500`}>
      <div className="flex items-start justify-between gap-2">
        <h3 className="font-mono text-base font-semibold text-slate-800 leading-tight">{circuit.name}</h3>
        <span className={`shrink-0 rounded-full px-2.5 py-0.5 text-xs font-bold tracking-wide ${cfg.badge}`}>
          {circuit.state.replace("_", "-")}
        </span>
      </div>

      <div className="mt-4 grid grid-cols-3 gap-2">
        <Metric
          label="Failure rate"
          value={`${circuit.failureRate.toFixed(1)}%`}
          accent={circuit.failureRate >= circuit.failureRateThreshold ? "text-red-600" : "text-slate-800"}
        />
        <Metric label="Calls" value={String(circuit.calls)} />
        <Metric
          label="Failures"
          value={String(circuit.failures)}
          accent={circuit.failures > 0 ? "text-red-600" : "text-slate-400"}
        />
      </div>

      <div className="mt-4 space-y-1">
        <div className="flex justify-between text-xs text-slate-400">
          <span>Failure rate</span>
          <span>threshold {circuit.failureRateThreshold.toFixed(0)}%</span>
        </div>
        <div className="h-1.5 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            className={`h-full rounded-full transition-all duration-700 ${cfg.barColor}`}
            style={{ width: `${Math.min(100, circuit.failureRate)}%` }}
          />
        </div>
      </div>

      <p className="mt-3 text-xs text-slate-400">
        {circuit.state === "CLOSED"
          ? "Circuit closed — passing traffic"
          : circuit.state === "HALF_OPEN"
          ? "Probing — admitting test calls"
          : `Opened at ${formatTime(circuit.openedAt)}`}
      </p>
    </div>
  );
}

function Metric({
  label,
  value,
  accent = "text-slate-800",
}: {
  label: string;
  value: string;
  accent?: string;
}) {
  return (
    <div>
      <p className="text-xs uppercase tracking-wide text-slate-400">{label}</p>
      <p className={`mt-1 text-xl font-bold leading-none ${accent}`}>{value}</p>
    </div>
  );
}
