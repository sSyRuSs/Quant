"use client";

import { DivergenceScore } from "@/lib/types";

type DivergencePanelProps = {
  scores?: DivergenceScore[];
};

export default function DivergencePanel({ scores }: DivergencePanelProps) {
  if (!scores || scores.length === 0) {
    return null;
  }

  return (
    <div className="grid gap-3 grid-cols-1 md:grid-cols-2">
      {scores.map((score) => (
        <DivergenceCard
          key={`${score.baseAsset}-${score.compareAsset}`}
          score={score}
        />
      ))}
    </div>
  );
}

type DivergenceCardProps = {
  score: DivergenceScore;
};

function DivergenceCard({ score }: DivergenceCardProps) {
  const borderColor = getBorderColor(score);
  const statusIcon = getStatusIcon(score);
  const statusText = getStatusText(score);
  const tooltip = getTooltip(score);

  return (
    <div className={`rounded-lg border-2 ${borderColor} bg-slate-900/50 p-4`}>
      <div className="flex items-center justify-between mb-3">
        <div className="text-sm font-medium text-slate-300">
          {formatAssetPair(score.baseAsset, score.compareAsset)}
        </div>
        <div className="flex items-center gap-2">
          <span className="text-xs font-semibold">{statusText}</span>
          <span className="text-lg">{statusIcon}</span>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-2 text-xs mb-2">
        <div>
          <span className="text-slate-400">Correlation:</span>
          <span className="ml-2 font-mono text-slate-200">
            {score.correlation.toFixed(2)}
          </span>
        </div>
        <div>
          <span className="text-slate-400">Return diff:</span>
          <span className="ml-2 font-mono text-slate-200">
            {score.returnDiffPct.toFixed(1)}%
          </span>
        </div>
      </div>

      {score.isDiverging && (
        <div className="mt-2 text-xs text-slate-400 italic border-t border-slate-700 pt-2">
          {tooltip}
        </div>
      )}
    </div>
  );
}

function getBorderColor(score: DivergenceScore): string {
  if (!score.isDiverging) {
    return "border-green-600";
  }
  if (score.direction === "INVERSE") {
    return "border-red-600";
  }
  return "border-amber-500";
}

function getStatusIcon(score: DivergenceScore): string {
  if (!score.isDiverging) {
    return "✅";
  }
  if (score.direction === "INVERSE") {
    return "⚠️";
  }
  return "🔴";
}

function getStatusText(score: DivergenceScore): string {
  return score.isDiverging ? "DIVERGING" : "ALIGNED";
}

function getTooltip(score: DivergenceScore): string {
  switch (score.direction) {
    case "BTC_LEADING":
      return "BTC leading — alt-season setup possible, capital may rotate to alts";
    case "ALT_LEADING":
      return "Risk-on: alts leading, may precede broader rally";
    case "INVERSE":
      return "⚠️ Inverse divergence — watch for reversal or BTC-specific event";
    case "NONE":
    default:
      return "Correlated movement — no divergence";
  }
}

function formatAssetPair(base: string, compare: string): string {
  const baseSymbol = base.replace("USDT", "");
  const compareSymbol = compare.replace("USDT", "");
  return `${baseSymbol} vs ${compareSymbol}`;
}
