import type { Config } from "tailwindcss";

const config: Config = {
  content: ["./app/**/*.{ts,tsx}", "./components/**/*.{ts,tsx}", "./lib/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        surface: "#101418",
        panel: "#151b20",
        muted: "#8b98a5",
        accent: "#22c55e",
        risk: "#f43f5e",
        warn: "#f59e0b"
      }
    }
  },
  plugins: []
};

export default config;
