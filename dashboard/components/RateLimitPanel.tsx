import type { RateLimitOverview } from "@/lib/types";
import { formatKey, formatNumber } from "@/lib/format";

export function RateLimitPanel({ overview }: { overview: RateLimitOverview }) {
  const total = overview.allowed + overview.blocked;
  const blockedPct = total === 0 ? 0 : (overview.blocked / total) * 100;
  const allowedPct = 100 - blockedPct;

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="text-xs font-semibold uppercase tracking-widest text-slate-400">Rate Limiting</h3>

      <div className="mt-4 grid grid-cols-2 gap-3">
        <StatBox label="Allowed" value={formatNumber(overview.allowed)} accent="text-emerald-600" bg="bg-emerald-50" border="border-emerald-100" />
        <StatBox label="Blocked" value={formatNumber(overview.blocked)} accent="text-red-600" bg="bg-red-50" border="border-red-100" />
      </div>

      <div className="mt-4 space-y-1.5">
        <div className="flex justify-between text-xs text-slate-400">
          <span>Traffic distribution</span>
          <span>{blockedPct.toFixed(1)}% blocked</span>
        </div>
        <div className="flex h-2 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            className="h-full bg-emerald-500 transition-all duration-700"
            style={{ width: `${allowedPct}%` }}
          />
          <div
            className="h-full bg-red-500 transition-all duration-700"
            style={{ width: `${blockedPct}%` }}
          />
        </div>
        <div className="flex justify-between text-xs text-slate-400">
          <span>allowed</span>
          <span>blocked</span>
        </div>
      </div>

      <div className="mt-5">
        <p className="text-xs font-medium uppercase tracking-widest text-slate-400">Top blocked keys</p>
        <ul className="mt-2.5 space-y-2">
          {overview.topBlocked.length === 0 ? (
            <li className="text-sm text-slate-400">No blocked requests</li>
          ) : (
            overview.topBlocked.map((entry) => (
              <li key={entry.key} className="flex items-center justify-between gap-3">
                <span className="truncate font-mono text-xs text-slate-600">{formatKey(entry.key)}</span>
                <span className="shrink-0 rounded-md bg-red-50 px-2 py-0.5 text-xs font-bold text-red-600 ring-1 ring-red-100">
                  {entry.count}×
                </span>
              </li>
            ))
          )}
        </ul>
      </div>
    </div>
  );
}

function StatBox({
  label,
  value,
  accent,
  bg,
  border,
}: {
  label: string;
  value: string;
  accent: string;
  bg: string;
  border: string;
}) {
  return (
    <div className={`rounded-lg border ${border} ${bg} px-3 py-3`}>
      <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</p>
      <p className={`mt-1 text-2xl font-bold ${accent}`}>{value}</p>
    </div>
  );
}
