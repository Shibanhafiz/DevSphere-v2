import { Suspense } from "react";
import "./globals.css";
import AppShell from "@/components/app-shell";
import { SessionProvider } from "@/lib/api/session";

export const metadata = {
  title: "DevSphere — Build together",
  description: "A thoughtful workspace for developer collaboration and project intelligence.",
};

export default function RootLayout({ children }) {
  return (
    <html lang="en" data-scroll-behavior="smooth">
      <body className="min-h-screen antialiased">
        <Suspense fallback={<div className="min-h-screen bg-[#f7f8fa]">{children}</div>}>
          <SessionProvider><AppShell>{children}</AppShell></SessionProvider>
        </Suspense>
      </body>
    </html>
  );
}
