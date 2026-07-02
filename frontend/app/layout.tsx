import "./globals.css";

export const metadata = {
  title: "Crypto Quant Dashboard",
  description: "Real-time crypto derivatives dashboard for BTC, ETH, and SOL"
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
