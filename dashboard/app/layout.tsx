import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "rate-guardian",
  description: "Live state of distributed rate limiters and circuit breakers",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body className="min-h-screen antialiased">{children}</body>
    </html>
  );
}
