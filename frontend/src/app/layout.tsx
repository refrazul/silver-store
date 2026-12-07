import type { Metadata, Viewport } from "next";
import "./globals.css";

export const metadata: Metadata = {
  metadataBase: new URL(process.env.SITE_URL ?? "http://localhost:3000"),
  title: { default: "Silver Store — Joyería de plata", template: "%s · Silver Store" },
  description: "Joyería y accesorios de plata. Aparta tus piezas y recoge en tienda.",
  openGraph: { type: "website", locale: "es_MX", siteName: "Silver Store" },
};

export const viewport: Viewport = { themeColor: "#faf8f5" };

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="es-MX">
      <body>{children}</body>
    </html>
  );
}
