"use client";

import {
  Activity,
  ArrowDownRight,
  ArrowUpRight,
  Gauge,
  RadioTower,
  Waves,
} from "lucide-react";
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import type { ChartPoint, MarketMetric } from "@/lib/types";

const PRICE_FORMATTER = new Intl.NumberFormat("en-US", {
  maximumFractionDigits: 0,
});
const SMALL_PRICE_FORMATTER = new Intl.NumberFormat("en-US", {
  maximumFractionDigits: 2,
});
const COMPACT_FORMATTER = new Intl.NumberFormat("en-US", {
  notation: "compact",
  maximumFractionDigits: 2,
});

type Props = {
  metric: MarketMetric;
  points: ChartPoint[];
};

export function MetricCard({ metric, points }: Props) {
  const fundingColor = metric.fundingRate >= 0 ? "text-accent" : "text-risk";
  const deltaColor = metric.fundingRateDelta >= 0 ? "text-accent" : "text-risk";
  const basisBps = metric.basisBps ?? 0;
  const basisColor = basisBps < 0 ? "text-accent" : "text-risk";
  const BasisIcon = basisBps >= 0 ? ArrowUpRight : ArrowDownRight;
  const skew = metric.shortLiquidationsUsd - metric.longLiquidationsUsd;
  const DeltaIcon =
    metric.fundingRateDelta >= 0 ? ArrowUpRight : ArrowDownRight;

  return (
    <section className="rounded-lg border border-white/10 bg-panel p-4 shadow-2xl shadow-black/20">
      <div className="flex items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 text-sm text-muted">
            <RadioTower className="h-4 w-4" />
            <span>{metric.asset} perpetual</span>
          </div>
          <div className="mt-2 flex items-end gap-3">
            <h2 className="text-3xl font-semibold tracking-normal">
              ${formatPrice(metric.markPrice)}
            </h2>
            <div className="flex flex-col gap-0.5 pb-1">
              <div className="flex items-center gap-1.5">
                <span className={`text-sm ${fundingColor}`}>
                  {formatPercent(metric.fundingRate)} funding
                </span>
                <DeltaIcon className={`h-3.5 w-3.5 ${deltaColor}`} />
                <span className={`text-xs ${deltaColor}`}>
                  {formatPercent(Math.abs(metric.fundingRateDelta))}/hr
                </span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className={`text-xs ${basisColor}`}>
                  {formatBasis(basisBps)} basis
                </span>
                <BasisIcon className={`h-3 w-3 ${basisColor}`} />
              </div>
            </div>
          </div>
        </div>
        <div className="rounded-md border border-white/10 px-3 py-2 text-right">
          <p className="text-xs text-muted">Fear & Greed</p>
          <p className="text-lg font-semibold">{metric.fearGreedValue}</p>
          <p className="text-xs text-muted">{metric.fearGreedClassification}</p>
        </div>
      </div>

      <div className="mt-5 h-40">
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={points}>
            <defs>
              <linearGradient
                id={`vol-${metric.asset}`}
                x1="0"
                y1="0"
                x2="0"
                y2="1"
              >
                <stop offset="5%" stopColor="#22c55e" stopOpacity={0.45} />
                <stop offset="95%" stopColor="#22c55e" stopOpacity={0} />
              </linearGradient>
            </defs>
            <CartesianGrid stroke="#27313a" strokeDasharray="3 3" />
            <XAxis dataKey="time" hide />
            <YAxis hide domain={["auto", "auto"]} />
            <Tooltip
              contentStyle={{
                background: "#101418",
                border: "1px solid rgba(255,255,255,0.12)",
                borderRadius: 8,
              }}
              labelStyle={{ color: "#f6f8fa" }}
            />
            <Area
              type="monotone"
              dataKey="volatility"
              stroke="#22c55e"
              fill={`url(#vol-${metric.asset})`}
              strokeWidth={2}
              isAnimationActive={false}
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>

      <div className="mt-5 grid grid-cols-2 gap-3 text-sm">
        <Metric
          icon={<Activity className="h-4 w-4" />}
          label="Open Interest"
          value={formatCompact(metric.openInterest)}
        />
        <Metric
          icon={<Waves className="h-4 w-4" />}
          label="Volatility"
          value={`${metric.realizedVolatility.toFixed(2)}%`}
        />
        <Metric
          icon={<ArrowDownRight className="h-4 w-4 text-risk" />}
          label="Long Liq."
          value={formatCompact(metric.longLiquidationsUsd)}
        />
        <Metric
          icon={<ArrowUpRight className="h-4 w-4 text-accent" />}
          label="Short Liq."
          value={formatCompact(metric.shortLiquidationsUsd)}
        />
      </div>

      <div className="mt-4 flex items-center gap-2 border-t border-white/10 pt-3 text-xs text-muted">
        <Gauge className="h-4 w-4" />
        <span>
          Liq. skew {skew >= 0 ? "+" : ""}
          {formatCompact(skew)} USD
        </span>
      </div>
    </section>
  );
}

function Metric({
  icon,
  label,
  value,
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
}) {
  return (
    <div className="rounded-md bg-white/[0.03] p-3">
      <div className="flex items-center gap-2 text-muted">
        {icon}
        <span>{label}</span>
      </div>
      <p className="mt-1 text-base font-semibold">{value}</p>
    </div>
  );
}

function formatPrice(value: number) {
  return value > 1000
    ? PRICE_FORMATTER.format(value)
    : SMALL_PRICE_FORMATTER.format(value);
}

function formatBasis(value: number) {
  return `${value >= 0 ? "+" : ""}${value.toFixed(1)} bps`;
}

function formatPercent(value: number) {
  return `${(value * 100).toFixed(4)}%`;
}

function formatCompact(value: number) {
  return COMPACT_FORMATTER.format(value);
}
