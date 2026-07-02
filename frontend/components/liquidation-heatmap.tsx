"use client";

import { Asset, LiquidationZone } from "@/lib/types";
import { useEffect, useState } from "react";

type LiquidationHeatmapProps = {
  symbol: Asset;
  apiUrl: string;
};

export function LiquidationHeatmap({
  symbol,
  apiUrl,
}: LiquidationHeatmapProps) {
  const [zones, setZones] = useState<LiquidationZone[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [currentPrice, setCurrentPrice] = useState<number | null>(null);

  useEffect(() => {
    const fetchZones = async () => {
      try {
        const response = await fetch(
          `${apiUrl}/api/liquidation-heatmap?symbol=${symbol}USDT`,
        );
        if (!response.ok) {
          throw new Error(`HTTP ${response.status}`);
        }
        const data: LiquidationZone[] = await response.json();
        setZones(data);
        setError(null);

        // Determine current price (between highest LONG and lowest SHORT zone)
        const longZones = data.filter((z) => z.side === "LONG");
        const shortZones = data.filter((z) => z.side === "SHORT");
        if (longZones.length > 0 && shortZones.length > 0) {
          const highestLong = Math.max(...longZones.map((z) => z.price));
          const lowestShort = Math.min(...shortZones.map((z) => z.price));
          setCurrentPrice((highestLong + lowestShort) / 2);
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to fetch");
      } finally {
        setLoading(false);
      }
    };

    fetchZones();
    const interval = setInterval(fetchZones, 30000);
    return () => clearInterval(interval);
  }, [symbol, apiUrl]);

  if (loading) {
    return (
      <div className="rounded-lg border border-white/10 bg-card p-6">
        <h3 className="text-lg font-medium text-foreground">
          Liquidation Zones — {symbol}
        </h3>
        <div className="mt-4 space-y-2">
          {[...Array(8)].map((_, i) => (
            <div
              key={i}
              className="h-8 w-full animate-pulse rounded bg-white/5"
            />
          ))}
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-lg border border-white/10 bg-card p-6">
        <h3 className="text-lg font-medium text-foreground">
          Liquidation Zones — {symbol}
        </h3>
        <div className="mt-4 text-sm text-red-400">Error: {error}</div>
      </div>
    );
  }

  if (zones.length === 0) {
    return (
      <div className="rounded-lg border border-white/10 bg-card p-6">
        <h3 className="text-lg font-medium text-foreground">
          Liquidation Zones — {symbol}
        </h3>
        <div className="mt-4 text-sm text-muted">No data available</div>
      </div>
    );
  }

  // Sort zones by price descending (highest at top)
  const sortedZones = [...zones].sort((a, b) => b.price - a.price);

  const formatPrice = (price: number) => {
    if (price >= 10000) return `$${(price / 1000).toFixed(1)}k`;
    if (price >= 1000) return `$${(price / 1000).toFixed(2)}k`;
    return `$${price.toFixed(2)}`;
  };

  return (
    <div className="rounded-lg border border-white/10 bg-card p-6">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-medium text-foreground">
          Liquidation Zones — {symbol}
        </h3>
        <div className="text-xs text-muted">
          Estimated price levels where liquidations cluster
        </div>
      </div>

      <div className="mt-6 space-y-1.5">
        {sortedZones.map((zone, idx) => {
          const isCurrentPrice =
            currentPrice !== null && Math.abs(zone.price - currentPrice) < 1;
          const isShort = zone.side === "SHORT";
          const barColor = isShort ? "bg-rose-500/70" : "bg-emerald-500/70";
          const labelColor = isShort ? "text-rose-400" : "text-emerald-400";
          const barWidth = `${zone.intensity * 100}%`;

          return (
            <div key={idx} className="relative">
              {isCurrentPrice && (
                <div className="absolute inset-0 border-l-2 border-yellow-500/60 bg-yellow-500/5" />
              )}
              <div className="flex items-center gap-3 py-1">
                <div className="w-20 shrink-0 text-right text-xs font-mono text-muted">
                  {formatPrice(zone.price)}
                </div>
                <div className="relative h-6 flex-1 rounded bg-white/5">
                  <div
                    className={`h-full rounded transition-all ${barColor}`}
                    style={{ width: barWidth }}
                  />
                </div>
                <div
                  className={`w-12 shrink-0 text-xs font-medium ${labelColor}`}
                >
                  {zone.side}
                </div>
              </div>
            </div>
          );
        })}
      </div>

      <div className="mt-4 flex items-center gap-4 border-t border-white/10 pt-4 text-xs text-muted">
        <div className="flex items-center gap-2">
          <div className="h-2 w-2 rounded-full bg-emerald-500/70" />
          <span>LONG liquidations (below price)</span>
        </div>
        <div className="flex items-center gap-2">
          <div className="h-2 w-2 rounded-full bg-rose-500/70" />
          <span>SHORT liquidations (above price)</span>
        </div>
      </div>
    </div>
  );
}
