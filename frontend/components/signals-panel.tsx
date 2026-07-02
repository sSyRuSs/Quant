"use client";

import { AlertTriangle, Bell, CircleCheck, Radio } from "lucide-react";
import type { MarketSignal, SourceHealth } from "@/lib/types";

type Props = {
  signals: MarketSignal[];
  health: SourceHealth[];
};

export function SignalsPanel({ signals, health }: Props) {
  const hasSignals = signals.length > 0;

  return (
    <section className="grid gap-4 lg:grid-cols-[minmax(0,1.5fr)_minmax(280px,0.8fr)]">
      <div className="rounded-lg border border-white/10 bg-panel p-4">
        <div className="flex items-center justify-between gap-4">
          <div>
            <h2 className="text-lg font-semibold">Trading signals</h2>
            <p className="text-sm text-muted">Funding, liquidation, volatility, and open-interest alerts.</p>
          </div>
          <Bell className="h-5 w-5 text-accent" />
        </div>

        <div className="mt-4 grid gap-3">
          {hasSignals ? (
            signals.map((signal) => (
              <SignalRow key={`${signal.asset}-${signal.type}-${signal.createdAt}`} signal={signal} />
            ))
          ) : (
            <div className="rounded-md border border-white/10 bg-white/[0.03] p-4 text-sm text-muted">
              No active signal. Market telemetry is inside the configured thresholds.
            </div>
          )}
        </div>
      </div>

      <div className="rounded-lg border border-white/10 bg-panel p-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold">Source health</h2>
          <Radio className="h-5 w-5 text-muted" />
        </div>
        <div className="mt-4 grid gap-2">
          {health.map((item) => (
            <div key={item.source} className="flex items-start justify-between gap-3 rounded-md bg-white/[0.03] p-3 text-sm">
              <div>
                <p className="font-medium">{formatSource(item.source)}</p>
                <p className="mt-1 text-xs text-muted">{item.status}</p>
              </div>
              <span className={`mt-1 h-2.5 w-2.5 shrink-0 rounded-full ${item.healthy ? "bg-accent" : "bg-warn"}`} />
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}

function SignalRow({ signal }: { signal: MarketSignal }) {
  const tone = {
    CRITICAL: "border-risk/50 bg-risk/10 text-risk",
    WARNING: "border-warn/50 bg-warn/10 text-warn",
    INFO: "border-white/10 bg-white/[0.03] text-accent"
  }[signal.severity];

  return (
    <div className={`rounded-md border p-3 ${tone}`}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          {signal.severity === "INFO" ? <CircleCheck className="h-4 w-4" /> : <AlertTriangle className="h-4 w-4" />}
          <span className="font-semibold">{signal.asset}</span>
          <span className="text-xs uppercase tracking-normal">{signal.type.replaceAll("_", " ")}</span>
        </div>
        <span className="text-xs">{signal.severity}</span>
      </div>
      <p className="mt-2 text-sm text-white">{signal.message}</p>
      <p className="mt-1 text-xs text-muted">
        Value {formatNumber(signal.value)} / threshold {formatNumber(signal.threshold)}
      </p>
    </div>
  );
}

function formatSource(source: string) {
  return source
    .split("-")
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(" ");
}

function formatNumber(value: number) {
  const abs = Math.abs(value);
  if (abs > 1000) {
    return new Intl.NumberFormat("en", { notation: "compact", maximumFractionDigits: 2 }).format(value);
  }
  return value.toLocaleString("en", { maximumFractionDigits: 6 });
}
