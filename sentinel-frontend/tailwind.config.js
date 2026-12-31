/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        // Design tokens taken directly from the product brief's palette
        // (Section 4.4). Referenced as Tailwind utilities (bg-bg-main,
        // text-text-secondary, border-border, etc.) everywhere in the UI
        // rather than literal hex values, so the whole theme can be
        // re-tuned from this one file.
        "bg-main": "#0D1017",
        "bg-sidebar": "#10141D",
        "bg-card": "#171C26",
        "bg-elevated": "#1C2330",
        "accent-primary": "#18B7A5",
        "accent-secondary": "#42C6D9",
        warning: "#E9B949",
        critical: "#E45B63",
        success: "#38B989",
        "text-primary": "#E9EDF4",
        "text-secondary": "#929BAC",
        border: "#232A38",
      },
      fontFamily: {
        sans: [
          "Inter",
          "ui-sans-serif",
          "system-ui",
          "-apple-system",
          "Segoe UI",
          "Roboto",
          "sans-serif",
        ],
        mono: ["JetBrains Mono", "ui-monospace", "SFMono-Regular", "monospace"],
      },
      boxShadow: {
        panel: "0 1px 2px 0 rgba(0,0,0,0.3)",
      },
      borderRadius: {
        lg: "10px",
        xl: "14px",
      },
    },
  },
  plugins: [],
};
