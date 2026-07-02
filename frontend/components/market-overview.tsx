"use client";

import { AlertTriangle } from "lucide-react";
import {
  Bar,
  BarChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import type { MarketMetric } from "@/lib/types";

export function MarketOverview({ metrics }: { metrics: MarketMetric[] }) {
  const data = metrics.map((metric) => ({
    asset: metric.asset,
    long: metric.longLiquidationsUsd,
    short: metric.shortLiquidationsUsd,
    oi: metric.openInterest,
  }));

  return (
    <section className="rounded-lg border border-white/10 bg-panel p-4">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h2 className="text-lg font-semibold">
            Cross-asset liquidation pressure
          </h2>
          <p className="text-sm text-muted">
            Long and short liquidation USD, normalized by asset.
          </p>
        </div>
      </div>
      <div className="mt-4 h-64">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={data}>
            <XAxis dataKey="asset" stroke="#8b98a5" />
            <YAxis stroke="#8b98a5" tickFormatter={(value) => compact(value)} />
            <Tooltip
              cursor={{ fill: "rgba(255,255,255,0.04)" }}
              contentStyle={{
                background: "#101418",
                border: "1px solid rgba(255,255,255,0.12)",
                borderRadius: 8,
              }}
            />
            <Bar
              dataKey="long"
              name="Long liquidations"
              fill="#f43f5e"
              radius={[4, 4, 0, 0]}
            />
            <Bar
              dataKey="short"
              name="Short liquidations"
              fill="#22c55e"
              radius={[4, 4, 0, 0]}
            />
          </BarChart>
        </ResponsiveContainer>
      </div>

      <div className="mt-4 grid grid-cols-3 gap-3">
        {metrics.map((metric) => (
          <ImbalanceGauge key={metric.asset} metric={metric} />
        ))}
      </div>
    </section>
  );
}

function ImbalanceGauge({ metric }: { metric: MarketMetric }) {
  const ratio = metric.liquidationImbalanceRatio;
  const isCascadeRisk = ratio > 5 || ratio < 0.2;
  const riskColor = isCascadeRisk ? "text-warn" : "text-muted";
  const bgColor = isCascadeRisk
    ? "bg-warn/10 border-warn/40"
    : "bg-white/[0.03] border-white/10";

  const side = ratio > 1 ? "LONG" : "SHORT";
  const displayRatio = ratio > 1 ? ratio : 1 / ratio;

  return (
    <div className={`rounded-md border p-3 ${bgColor}`}>
      <div className="flex items-center justify-between gap-2">
        <span className="text-sm font-semibold">{metric.asset}</span>
        {isCascadeRisk && <AlertTriangle className="h-4 w-4 text-warn" />}
      </div>
      <div className={`mt-2 text-xs ${riskColor}`}>
        {displayRatio.toFixed(2)}:1 {side}
      </div>
      <p className="mt-1 text-xs text-muted">
        Cascade risk: {isCascadeRisk ? "HIGH" : "LOW"}
      </p>
    </div>
  );
}

function compact(value: number) {
  return new Intl.NumberFormat("en", {
    notation: "compact",
    maximumFractionDigits: 1,
  }).format(value);
}
