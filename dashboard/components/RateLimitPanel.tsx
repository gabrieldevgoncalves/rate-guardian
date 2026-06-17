import type { RateLimitOverview } from "@/lib/types";

export function RateLimitPanel({ overview }: { overview: RateLimitOverview }) {
  const total = overview.allowed + overview.blocked;
  const blockedPct = total === 0 ? 0 : (overview.blocked / total) * 100;

  return (
    <div className="rounded-xl border border-white/10 bg-white/5 p-5 shadow-lg">
      <h3 className="text-lg font-semibold text-gray-100">Rate limiting</h3>

      <div className="mt-4 grid grid-cols-2 gap-4">
        <Stat label="Allowed" value={overview.allowed} accent="text-emerald-400" />
        <Stat label="Blocked" value={overview.blocked} accent="text-red-400" />
      </div>

      <div className="mt-4 h-2 w-full overflow-hidden rounded-full bg-white/10">
        <div className="h-full bg-red-500" style={{ width: `${blockedPct}%` }} />
      </div>

      <div className="mt-5">
        <p className="text-xs uppercase tracking-wide text-gray-500">Top blocked keys</p>
        <ul className="mt-2 space-y-1">
          {overview.topBlocked.length === 0 ? (
            <li className="text-sm text-gray-600">No blocked requests yet</li>
          ) : (
            overview.topBlocked.map((entry) => (
              <li key={entry.key} className="flex justify-between font-mono text-sm text-gray-300">
                <span className="truncate">{entry.key}</span>
                <span className="text-red-400">{entry.count}</span>
              </li>
            ))
          )}
        </ul>
      </div>
    </div>
  );
}

function Stat({ label, value, accent }: { label: string; value: number; accent: string }) {
  return (
    <div>
      <p className="text-xs uppercase tracking-wide text-gray-500">{label}</p>
      <p className={`mt-1 text-3xl font-bold ${accent}`}>{value}</p>
    </div>
  );
}
