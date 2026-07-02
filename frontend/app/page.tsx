"use client";

import { Database, Server, Zap } from "lucide-react";
import { ControlsPanel } from "@/components/controls-panel";
import { CorrelationHeatmap } from "@/components/correlation-heatmap";
import DivergencePanel from "@/components/divergence-panel";
import { LiquidationHeatmap } from "@/components/liquidation-heatmap";
import { MarketOverview } from "@/components/market-overview";
import { MetricCard } from "@/components/metric-card";
import { RegimeBadge } from "@/components/regime-badge";
import { SignalsPanel } from "@/components/signals-panel";
import { useMarketStream } from "@/lib/use-market-stream";

const SERVER_TIME_FORMATTER = new Intl.DateTimeFormat("en-US", {
  dateStyle: "medium",
  timeStyle: "medium",
  timeZone: "UTC",
});

export default function DashboardPage() {
  const { frame, connected, series, source } = useMarketStream();
  const degradedSources = frame.health.filter((item) => !item.healthy).length;
  const apiUrl = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

  return (
    <main className="min-h-screen bg-[#0b0f12]">
      <div className="mx-auto flex w-full max-w-7xl flex-col gap-5 px-4 py-5 sm:px-6 lg:px-8">
        <header className="flex flex-col justify-between gap-4 border-b border-white/10 pb-5 lg:flex-row lg:items-end">
          <div>
            <div className="flex items-center gap-2 text-sm text-muted">
              <Zap className="h-4 w-4 text-accent" />
              <span>Real-time derivatives telemetry</span>
            </div>
            <h1 className="mt-2 text-3xl font-semibold tracking-normal sm:text-4xl">
              Crypto Quant Dashboard
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-muted">
              Funding, open interest, liquidation pressure, sentiment, and
              realized volatility for BTC, ETH, and SOL.
            </p>
          </div>

          <div className="flex flex-wrap gap-2 text-sm">
            <StatusChip
              active={connected}
              label={connected ? "Live WebSocket" : "Reconnecting"}
            />
            <StatusChip
              active={source !== "sample"}
              label={source === "sample" ? "Sample fallback" : `${source} data`}
              icon={<Server className="h-4 w-4" />}
            />
            <StatusChip
              active={degradedSources === 0}
              label={
                degradedSources === 0
                  ? "Sources healthy"
                  : `${degradedSources} source alerts`
              }
              icon={<Database className="h-4 w-4" />}
            />
          </div>
        </header>

        <RegimeBadge regime={frame.regime} />

        <DivergencePanel scores={frame.divergenceScores} />

        <section className="grid market-grid gap-4">
          {frame.metrics.map((metric) => (
            <MetricCard
              key={metric.asset}
              metric={metric}
              points={series[metric.asset] ?? []}
            />
          ))}
        </section>

        <SignalsPanel signals={frame.signals} health={frame.health} />

        <ControlsPanel />

        <MarketOverview metrics={frame.metrics} />

        <CorrelationHeatmap data={frame.correlationMatrix} />

        <LiquidationHeatmap symbol="BTC" apiUrl={apiUrl} />

        <footer className="flex flex-col justify-between gap-2 border-t border-white/10 py-4 text-xs text-muted sm:flex-row">
          <span suppressHydrationWarning>
            Server time:{" "}
            {SERVER_TIME_FORMATTER.format(new Date(frame.serverTime))} UTC
          </span>
          <span>Public market data only. Not investment advice.</span>
        </footer>
      </div>
    </main>
  );
}

function StatusChip({
  active,
  label,
  icon,
}: {
  active: boolean;
  label: string;
  icon?: React.ReactNode;
}) {
  return (
    <span className="inline-flex items-center gap-2 rounded-md border border-white/10 bg-white/[0.03] px-3 py-2">
      {icon ?? (
        <span
          className={`h-2.5 w-2.5 rounded-full ${active ? "bg-accent" : "bg-warn"}`}
        />
      )}
      {label}
    </span>
  );
}
