export type Asset = "BTC" | "ETH" | "SOL";

export type MarketMetric = {
  asset: Asset;
  fundingRate: number;
  fundingRateDelta: number;
  openInterest: number;
  longLiquidationsUsd: number;
  shortLiquidationsUsd: number;
  liquidationImbalanceRatio: number;
  fearGreedValue: number;
  fearGreedClassification: string;
  realizedVolatility: number;
  markPrice: number;
  basisBps?: number;
  updatedAt: string;
};

export type SignalSeverity = "INFO" | "WARNING" | "CRITICAL";

export type SignalType =
  | "FUNDING_EXTREME"
  | "FUNDING_CHANGE"
  | "FUNDING_RATE_ACCELERATION"
  | "LIQUIDATION_IMBALANCE"
  | "LIQUIDATION_SPIKE"
  | "LIQUIDATION_CASCADE_RISK"
  | "VOLATILITY_EXPANSION"
  | "OPEN_INTEREST_EXPANSION"
  | "OPEN_INTEREST_CHANGE"
  | "BASIS_EXTREME"
  | "PRICE_DIVERGENCE";

export type MarketSignal = {
  asset: Asset;
  type: SignalType;
  severity: SignalSeverity;
  message: string;
  value: number;
  threshold: number;
  baseline?: number | null;
  windowSeconds?: number | null;
  createdAt: string;
};

export type AlertOperator = "ABOVE" | "BELOW" | "ABS_ABOVE";

export type AlertRule = {
  id: string;
  asset: Asset;
  type: SignalType;
  operator: AlertOperator;
  threshold: number;
  enabled: boolean;
  severity: SignalSeverity;
  updatedAt: string;
};

export type AssetConfig = {
  asset: Asset;
  symbol: string;
  enabled: boolean;
};

export type BacktestEvent = {
  timestamp: string;
  type: SignalType;
  severity: SignalSeverity;
  value: number;
  threshold: number;
};

export type BacktestResult = {
  asset: Asset;
  triggerCount: number;
  maxSeverity: SignalSeverity;
  events: BacktestEvent[];
};

export type SourceHealth = {
  source: string;
  healthy: boolean;
  status: string;
  checkedAt: string;
};

export type CorrelationMatrix = {
  window: string;
  correlations: Record<string, Record<string, number>>;
  sampleSize: number;
  computedAt: number;
};

export type MarketRegime = 'RISK_ON' | 'RISK_OFF' | 'SQUEEZE' | 'DISTRIBUTION' | 'CHOPPY';

export type RegimeSnapshot = {
  regime: MarketRegime;
  label: string;
  description: string;
  signals: Record<string, string>;
  detectedAt: number;
};

export type LiquidationZone = {
  price: number;
  intensity: number;
  side: 'LONG' | 'SHORT';
  symbol: string;
};

export type DivergenceScore = {
  baseAsset: string;
  compareAsset: string;
  correlation: number;
  returnDiffPct: number;
  isDiverging: boolean;
  direction: 'BTC_LEADING' | 'ALT_LEADING' | 'INVERSE' | 'NONE';
  computedAt: number;
};

export type DashboardFrame = {
  metrics: MarketMetric[];
  signals: MarketSignal[];
  health: SourceHealth[];
  serverTime: string;
  correlationMatrix?: CorrelationMatrix;
  regime?: RegimeSnapshot;
  divergenceScores?: DivergenceScore[];
};

export type ChartPoint = {
  time: string;
  fundingRate: number;
  openInterest: number;
  volatility: number;
};

export type StreamSource = "live" | "snapshot" | "sample";
