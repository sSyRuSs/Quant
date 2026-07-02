"use client";

import { ChevronDown, ChevronUp } from "lucide-react";
import { useState } from "react";
import type { RegimeSnapshot } from "@/lib/types";

type RegimeColors = {
  bg: string;
  text: string;
  dot: string;
  border: string;
};

const REGIME_COLORS: Record<string, RegimeColors> = {
  RISK_ON: {
    bg: "bg-green-950/40",
    text: "text-green-400",
    dot: "bg-green-500",
    border: "border-green-800/50",
  },
  RISK_OFF: {
    bg: "bg-red-950/40",
    text: "text-red-400",
    dot: "bg-red-500",
    border: "border-red-800/50",
  },
  SQUEEZE: {
    bg: "bg-amber-950/40",
    text: "text-amber-400",
    dot: "bg-amber-500 animate-pulse",
    border: "border-amber-800/50",
  },
  DISTRIBUTION: {
    bg: "bg-purple-950/40",
    text: "text-purple-400",
    dot: "bg-purple-500",
    border: "border-purple-800/50",
  },
  CHOPPY: {
    bg: "bg-gray-800/40",
    text: "text-gray-400",
    dot: "bg-gray-500",
    border: "border-gray-700/50",
  },
};

export function RegimeBadge({ regime }: { regime?: RegimeSnapshot }) {
  const [expanded, setExpanded] = useState(false);

  if (!regime) {
    return null;
  }

  const colors = REGIME_COLORS[regime.regime] || REGIME_COLORS.CHOPPY;
  const detectedDate = new Date(regime.detectedAt);
  const minutesAgo = Math.floor((Date.now() - detectedDate.getTime()) / 60000);

  return (
    <div
      className={`rounded-lg border ${colors.border} ${colors.bg} p-4 transition-all`}
    >
      <div className="flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div
            className={`h-3 w-3 rounded-full ${colors.dot}`}
            aria-label="Regime indicator"
          />
          <div>
            <div className={`text-lg font-semibold ${colors.text}`}>
              {regime.label}
            </div>
            <div className="text-sm text-muted">{regime.description}</div>
          </div>
        </div>
        <button
          onClick={() => setExpanded(!expanded)}
          className="flex items-center gap-1 rounded-md px-3 py-2 text-xs text-muted hover:bg-white/5 transition-colors"
          aria-expanded={expanded}
          aria-label={expanded ? "Hide signals" : "Show signals"}
        >
          Signals
          {expanded ? (
            <ChevronUp className="h-4 w-4" />
          ) : (
            <ChevronDown className="h-4 w-4" />
          )}
        </button>
      </div>

      {expanded && (
        <div className="mt-4 border-t border-white/10 pt-4">
          <div className="grid grid-cols-2 gap-3 text-sm sm:grid-cols-3 lg:grid-cols-5">
            {Object.entries(regime.signals).map(([key, value]) => (
              <div key={key} className="flex flex-col gap-1">
                <span className="text-xs text-muted uppercase tracking-wider">
                  {key.replace(/([A-Z])/g, " $1").trim()}
                </span>
                <span className={`font-mono ${colors.text}`}>{value}</span>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="mt-3 text-xs text-muted">
        Detected {minutesAgo === 0 ? "now" : `${minutesAgo}m ago`}
      </div>
    </div>
  );
}
