import type { CorrelationMatrix } from "@/lib/types";

type Props = {
  data: CorrelationMatrix | undefined;
};

const ASSETS = ["BTC", "ETH", "SOL"];

function getCorrelationColor(correlation: number): string {
  if (correlation >= 0) {
    // Green for positive correlation: 0 → neutral gray, 1 → deep green
    const lightness = 50 - correlation * 15; // 50% to 35%
    const saturation = 30 + correlation * 41; // 30% to 71%
    return `hsl(142, ${saturation}%, ${lightness}%)`;
  } else {
    // Red for negative correlation: 0 → neutral gray, -1 → deep red
    const absCorr = Math.abs(correlation);
    const lightness = 50 - absCorr * 5; // 50% to 45%
    const saturation = 30 + absCorr * 42; // 30% to 72%
    return `hsl(0, ${saturation}%, ${lightness}%)`;
  }
}

export function CorrelationHeatmap({ data }: Props) {
  if (!data) {
    return (
      <div className="rounded-lg border border-zinc-700 bg-zinc-800 p-4">
        <h3 className="text-sm font-medium text-zinc-300 mb-3">
          Correlation Matrix
        </h3>
        <div className="text-sm text-zinc-500 text-center py-8">
          No correlation data available
        </div>
      </div>
    );
  }

  const { correlations, sampleSize, window } = data;

  return (
    <div className="rounded-lg border border-zinc-700 bg-zinc-800 p-4">
      <h3 className="text-sm font-medium text-zinc-300 mb-3">
        Correlation Matrix ({window})
      </h3>

      <div className="overflow-x-auto">
        <table className="w-full border-collapse">
          <thead>
            <tr>
              <th className="p-2 text-xs font-medium text-zinc-400 text-left"></th>
              {ASSETS.map((asset) => (
                <th
                  key={asset}
                  className="p-2 text-xs font-medium text-zinc-400 text-center"
                >
                  {asset}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {ASSETS.map((rowAsset) => (
              <tr key={rowAsset}>
                <td className="p-2 text-xs font-medium text-zinc-400">
                  {rowAsset}
                </td>
                {ASSETS.map((colAsset) => {
                  const correlation = correlations[rowAsset]?.[colAsset] ?? 0;
                  const isDiagonal = rowAsset === colAsset;
                  const bgColor = isDiagonal
                    ? "hsl(220, 9%, 30%)"
                    : getCorrelationColor(correlation);

                  return (
                    <td
                      key={colAsset}
                      className="p-2 text-center"
                      style={{
                        backgroundColor: bgColor,
                        border: "1px solid hsl(220, 9%, 25%)",
                      }}
                    >
                      <span
                        className={`text-sm font-mono ${
                          isDiagonal
                            ? "text-zinc-400"
                            : "text-zinc-50 font-semibold"
                        }`}
                      >
                        {correlation.toFixed(2)}
                      </span>
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="mt-3 text-xs text-zinc-500">
        Sample size: {sampleSize} data points • Window: {window}
      </div>
    </div>
  );
}
