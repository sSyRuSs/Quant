"use client";

import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";
import { useEffect, useMemo, useState } from "react";
import { sampleFrame } from "./sample-data";
import type { ChartPoint, DashboardFrame, MarketMetric, StreamSource } from "./types";

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
const WS_URL = process.env.NEXT_PUBLIC_WS_URL ?? "http://localhost:8080/ws";

export function useMarketStream() {
  const [frame, setFrame] = useState<DashboardFrame>(sampleFrame);
  const [connected, setConnected] = useState(false);
  const [source, setSource] = useState<StreamSource>("sample");
  const [series, setSeries] = useState<Record<string, ChartPoint[]>>({});

  useEffect(() => {
    fetch(`${API_URL}/api/metrics/snapshot`)
      .then((res) => (res.ok ? res.json() : sampleFrame))
      .then((snapshot: DashboardFrame) => {
        setFrame(snapshot);
        setSource("snapshot");
        appendSeries(snapshot.metrics);
        loadHistoricalSeries(snapshot.metrics);
      })
      .catch(() => {
        setFrame(sampleFrame);
        setSource("sample");
        appendSeries(sampleFrame.metrics);
      });

    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      reconnectDelay: 1500,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        setConnected(true);
        client.subscribe("/topic/metrics", (message) => {
          const next = JSON.parse(message.body) as DashboardFrame;
          setFrame(next);
          setSource("live");
          appendSeries(next.metrics);
        });
      },
      onDisconnect: () => setConnected(false),
      onStompError: () => setConnected(false),
      onWebSocketClose: () => setConnected(false)
    });

    client.activate();
    return () => {
      void client.deactivate();
    };
  }, []);

  function appendSeries(metrics: MarketMetric[]) {
    const time = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" });
    setSeries((current) => {
      const next = { ...current };
      for (const metric of metrics) {
        const points = next[metric.asset] ?? [];
        next[metric.asset] = [
          ...points.slice(-59),
          {
            time,
            fundingRate: metric.fundingRate * 100,
            openInterest: metric.openInterest,
            volatility: metric.realizedVolatility
          }
        ];
      }
      return next;
    });
  }

  function loadHistoricalSeries(metrics: MarketMetric[]) {
    for (const metric of metrics) {
      fetch(`${API_URL}/api/metrics/series?asset=${metric.asset}&limit=120`)
        .then((res) => (res.ok ? res.json() : []))
        .then((history: MarketMetric[]) => {
          if (!history.length) {
            return;
          }
          setSeries((current) => ({
            ...current,
            [metric.asset]: history.map(toChartPoint).slice(-120)
          }));
        })
        .catch(() => undefined);
    }
  }

  return useMemo(() => ({ frame, connected, series, source }), [frame, connected, series, source]);
}

function toChartPoint(metric: MarketMetric): ChartPoint {
  return {
    time: new Date(metric.updatedAt).toLocaleTimeString("en-US", {
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit"
    }),
    fundingRate: metric.fundingRate * 100,
    openInterest: metric.openInterest,
    volatility: metric.realizedVolatility
  };
}
