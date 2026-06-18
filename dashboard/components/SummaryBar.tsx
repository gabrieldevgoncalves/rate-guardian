import type { DashboardPayload } from "@/lib/types";
import { formatNumber } from "@/lib/format";

export function SummaryBar({ data, connected }: { data: DashboardPayload; connected: boolean }) {
  const openCircuits = data.circuits.filter((c) => c.state === "OPEN").length;
  const halfOpen = data.circuits.filter((c) => c.state === "HALF_OPEN").length;
  const total = data.rateLimits.allowed + data.rateLimits.blocked;
  const blockedPct = total === 0 ? 0 : ((data.rateLimits.blocked / total) * 100).toFixed(1);
  const healthy = openCircuits === 0;

  return (
    <div className="mt-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
      <SumCard
        label="System status"
        value={healthy ? "Healthy" : "Degraded"}
        sub={
          openCircuits > 0
            ? `${openCircuits} circuit${openCircuits > 1 ? "s" : ""} open`
            : "All circuits closed"
        }
        accent={healthy ? "text-emerald-600" : "text-red-600"}
        dot={healthy ? "bg-emerald-500" : "bg-red-500"}
      />
      <SumCard
        label="Circuits"
        value={String(data.circuits.length)}
        sub={
          halfOpen > 0
            ? `${halfOpen} half-open`
            : openCircuits > 0
            ? `${openCircuits} open`
            : "All closed"
        }
        accent="text-slate-800"
      />
      <SumCard
        label="Allowed"
        value={formatNumber(data.rateLimits.allowed)}
        sub="total requests"
        accent="text-emerald-600"
      />
      <SumCard
        label="Blocked"
        value={formatNumber(data.rateLimits.blocked)}
        sub={`${blockedPct}% of traffic`}
        accent={data.rateLimits.blocked > 0 ? "text-red-600" : "text-slate-400"}
      />
    </div>
  );
}

function SumCard({
  label,
  value,
  sub,
  accent,
  dot,
}: {
  label: string;
  value: string;
  sub: string;
  accent: string;
  dot?: string;
}) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white px-4 py-4 shadow-sm">
      <p className="text-xs font-medium uppercase tracking-widest text-slate-400">{label}</p>
      <div className="mt-2 flex items-center gap-2">
        {dot && <span className={`h-2 w-2 shrink-0 rounded-full ${dot}`} />}
        <p className={`text-2xl font-bold leading-none ${accent}`}>{value}</p>
      </div>
      <p className="mt-1.5 text-xs text-slate-400">{sub}</p>
    </div>
  );
}
