"use client";

import {
  Download,
  FlaskConical,
  ListChecks,
  SlidersHorizontal,
} from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import type {
  AlertOperator,
  AlertRule,
  Asset,
  AssetConfig,
  BacktestResult,
  SignalSeverity,
  SignalType,
} from "@/lib/types";

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
const ASSETS: Asset[] = ["BTC", "ETH", "SOL"];
const SIGNAL_TYPES: SignalType[] = [
  "FUNDING_EXTREME",
  "FUNDING_CHANGE",
  "FUNDING_RATE_ACCELERATION",
  "LIQUIDATION_IMBALANCE",
  "LIQUIDATION_SPIKE",
  "LIQUIDATION_CASCADE_RISK",
  "VOLATILITY_EXPANSION",
  "OPEN_INTEREST_EXPANSION",
  "OPEN_INTEREST_CHANGE",
];
const OPERATORS: AlertOperator[] = ["ABOVE", "BELOW", "ABS_ABOVE"];
const SEVERITIES: SignalSeverity[] = ["INFO", "WARNING", "CRITICAL"];

export function ControlsPanel() {
  const [assets, setAssets] = useState<AssetConfig[]>([]);
  const [rules, setRules] = useState<AlertRule[]>([]);
  const [draft, setDraft] = useState({
    asset: "BTC" as Asset,
    type: "FUNDING_EXTREME" as SignalType,
    operator: "ABS_ABOVE" as AlertOperator,
    threshold: "0.0003",
    severity: "WARNING" as SignalSeverity,
  });
  const [backtest, setBacktest] = useState<BacktestResult | null>(null);
  const [exportAsset, setExportAsset] = useState<Asset>("BTC");
  const [isExporting, setIsExporting] = useState(false);
  const [exportError, setExportError] = useState<string | null>(null);

  useEffect(() => {
    void refresh();
  }, []);

  async function refresh() {
    const [assetResponse, ruleResponse] = await Promise.all([
      fetch(`${API_URL}/api/assets`),
      fetch(`${API_URL}/api/alerts/rules`),
    ]);
    if (assetResponse.ok) {
      setAssets(await assetResponse.json());
    }
    if (ruleResponse.ok) {
      setRules(await ruleResponse.json());
    }
  }

  async function toggleAsset(asset: Asset, enabled: boolean) {
    const response = await fetch(`${API_URL}/api/assets/${asset}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ enabled }),
    });
    if (response.ok) {
      await refresh();
    }
  }

  async function createRule() {
    const response = await fetch(`${API_URL}/api/alerts/rules`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        ...draft,
        threshold: Number(draft.threshold),
        enabled: true,
      }),
    });
    if (response.ok) {
      await refresh();
    }
  }

  async function toggleRule(rule: AlertRule) {
    const response = await fetch(`${API_URL}/api/alerts/rules/${rule.id}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ enabled: !rule.enabled }),
    });
    if (response.ok) {
      await refresh();
    }
  }

  async function deleteRule(rule: AlertRule) {
    const response = await fetch(`${API_URL}/api/alerts/rules/${rule.id}`, {
      method: "DELETE",
    });
    if (response.ok) {
      await refresh();
    }
  }

  async function runBacktest(rule: AlertRule) {
    const response = await fetch(`${API_URL}/api/backtest/signals`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        asset: rule.asset,
        rule: {
          asset: rule.asset,
          type: rule.type,
          operator: rule.operator,
          threshold: rule.threshold,
          enabled: true,
          severity: rule.severity,
        },
      }),
    });
    if (response.ok) {
      setBacktest(await response.json());
    }
  }

  async function exportCsv() {
    setIsExporting(true);
    setExportError(null);
    try {
      const symbol =
        exportAsset === "BTC"
          ? "BTCUSDT"
          : exportAsset === "ETH"
            ? "ETHUSDT"
            : "SOLUSDT";
      const response = await fetch(
        `${API_URL}/api/metrics/export?symbol=${symbol}&format=csv`,
      );
      if (!response.ok) {
        const errorText = await response.text();
        setExportError(errorText || "Failed to export data");
        return;
      }
      const blob = await response.blob();
      const url = window.URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = `${symbol}_metrics.csv`;
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      window.URL.revokeObjectURL(url);
    } catch (error) {
      setExportError(error instanceof Error ? error.message : "Export failed");
    } finally {
      setIsExporting(false);
    }
  }

  const visibleRules = useMemo(() => rules.slice(0, 8), [rules]);

  return (
    <section className="grid gap-4 xl:grid-cols-[minmax(280px,0.7fr)_minmax(0,1.3fr)]">
      <div className="rounded-lg border border-white/10 bg-panel p-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold">Watchlist</h2>
          <SlidersHorizontal className="h-5 w-5 text-muted" />
        </div>
        <div className="mt-4 grid gap-2">
          {assets.map((item) => (
            <label
              key={item.asset}
              className="flex items-center justify-between rounded-md bg-white/[0.03] p-3 text-sm"
            >
              <span>
                <span className="font-semibold">{item.asset}</span>
                <span className="ml-2 text-xs text-muted">{item.symbol}</span>
              </span>
              <input
                type="checkbox"
                checked={item.enabled}
                onChange={(event) =>
                  void toggleAsset(item.asset, event.target.checked)
                }
              />
            </label>
          ))}
        </div>

        <div className="mt-4 border-t border-white/10 pt-4">
          <h3 className="text-sm font-semibold text-muted">
            Export Historical Data
          </h3>
          <div className="mt-2 flex gap-2">
            <Select
              value={exportAsset}
              values={ASSETS}
              onChange={(value) => setExportAsset(value as Asset)}
            />
            <button
              className="flex items-center gap-2 rounded-md bg-accent px-3 py-2 text-sm font-semibold text-black disabled:opacity-50"
              onClick={() => void exportCsv()}
              disabled={isExporting}
            >
              <Download className="h-4 w-4" />
              {isExporting ? "Exporting..." : "Export CSV"}
            </button>
          </div>
          {exportError && (
            <p className="mt-2 text-xs text-risk">{exportError}</p>
          )}
        </div>
      </div>

      <div className="rounded-lg border border-white/10 bg-panel p-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold">Alert rules</h2>
          <ListChecks className="h-5 w-5 text-muted" />
        </div>

        <div className="mt-4 grid gap-2 md:grid-cols-[0.7fr_1.2fr_0.9fr_0.8fr_0.8fr_auto]">
          <Select
            value={draft.asset}
            values={ASSETS}
            onChange={(value) => setDraft({ ...draft, asset: value as Asset })}
          />
          <Select
            value={draft.type}
            values={SIGNAL_TYPES}
            onChange={(value) =>
              setDraft({ ...draft, type: value as SignalType })
            }
          />
          <Select
            value={draft.operator}
            values={OPERATORS}
            onChange={(value) =>
              setDraft({ ...draft, operator: value as AlertOperator })
            }
          />
          <input
            className="rounded-md border border-white/10 bg-white/[0.03] px-3 py-2 text-sm"
            value={draft.threshold}
            onChange={(event) =>
              setDraft({ ...draft, threshold: event.target.value })
            }
          />
          <Select
            value={draft.severity}
            values={SEVERITIES}
            onChange={(value) =>
              setDraft({ ...draft, severity: value as SignalSeverity })
            }
          />
          <button
            className="rounded-md bg-accent px-3 py-2 text-sm font-semibold text-black"
            onClick={() => void createRule()}
          >
            Add
          </button>
        </div>

        <div className="mt-4 grid gap-2">
          {visibleRules.map((rule) => (
            <div
              key={rule.id}
              className="flex flex-wrap items-center justify-between gap-3 rounded-md bg-white/[0.03] p-3 text-sm"
            >
              <div>
                <span className="font-semibold">{rule.asset}</span>
                <span className="ml-2 text-muted">
                  {rule.type.replaceAll("_", " ")}
                </span>
                <span className="ml-2 text-xs text-muted">
                  {rule.operator} {formatThreshold(rule.threshold)}
                </span>
              </div>
              <div className="flex items-center gap-2">
                <button
                  className="rounded-md border border-white/10 px-2 py-1 text-xs"
                  onClick={() => void runBacktest(rule)}
                >
                  Test
                </button>
                <button
                  className="rounded-md border border-white/10 px-2 py-1 text-xs"
                  onClick={() => void toggleRule(rule)}
                >
                  {rule.enabled ? "Disable" : "Enable"}
                </button>
                <button
                  className="rounded-md border border-risk/40 px-2 py-1 text-xs text-risk"
                  onClick={() => void deleteRule(rule)}
                >
                  Delete
                </button>
              </div>
            </div>
          ))}
        </div>

        {backtest && (
          <div className="mt-4 rounded-md border border-white/10 bg-white/[0.03] p-3 text-sm">
            <div className="flex items-center gap-2 font-semibold">
              <FlaskConical className="h-4 w-4 text-accent" />
              <span>
                {backtest.asset} backtest: {backtest.triggerCount} triggers, max{" "}
                {backtest.maxSeverity}
              </span>
            </div>
            <p className="mt-1 text-xs text-muted">
              Showing first {Math.min(backtest.events.length, 5)} matching
              events from stored series.
            </p>
          </div>
        )}
      </div>
    </section>
  );
}

function Select({
  value,
  values,
  onChange,
}: {
  value: string;
  values: string[];
  onChange: (value: string) => void;
}) {
  return (
    <select
      className="rounded-md border border-white/10 bg-[#101418] px-3 py-2 text-sm"
      value={value}
      onChange={(event) => onChange(event.target.value)}
    >
      {values.map((item) => (
        <option key={item} value={item}>
          {item.replaceAll("_", " ")}
        </option>
      ))}
    </select>
  );
}

function formatThreshold(value: number) {
  return new Intl.NumberFormat("en-US", { maximumFractionDigits: 6 }).format(
    value,
  );
}
