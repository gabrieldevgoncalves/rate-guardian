export function formatKey(key: string): string {
  if (key === "0:0:0:0:0:0:0:1" || key === "::1") return "localhost (::1)";
  if (key === "127.0.0.1") return "localhost (127.0.0.1)";
  if (key === "0.0.0.0") return "0.0.0.0";
  if (key.includes(":") && key.split(":").length === 8) {
    const compressed = key.replace(/(^|:)0+(?=:|$)/g, ":").replace(/:{2,}/, "::");
    return compressed;
  }
  return key;
}

export function formatNumber(n: number): string {
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
  if (n >= 1_000) return `${(n / 1_000).toFixed(1)}k`;
  return String(n);
}

export function formatTime(epochMs: number): string {
  if (!epochMs) return "—";
  const date = new Date(epochMs);
  return date.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit", second: "2-digit" });
}
