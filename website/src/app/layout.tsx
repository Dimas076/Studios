import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "STUDIOS — Monochrome Audiophile Music for Android",
  description:
    "STUDIOS is an audiophile, Liquid Glass Android music client powered by Media3, a 24-unit native Rust DSP core, Xiaomi Hyper Island live lyrics, and Listen Together rooms.",
  icons: { icon: "/assets/user_favicon.png" },
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link
          href="https://fonts.googleapis.com/css2?family=Anton&family=Bebas+Neue&family=Bodoni+Moda:ital,wght@1,700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&family=Oswald:wght@600;700&family=Permanent+Marker&family=Playfair+Display:ital,wght@1,700&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&family=Rubik+Glitch&family=Syne:wght@700;800&family=Teko:wght@600;700&display=swap"
          rel="stylesheet"
        />
      </head>
      <body>{children}</body>
    </html>
  );
}
