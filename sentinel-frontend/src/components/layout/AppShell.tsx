import type { ReactNode } from "react";
import { Sidebar } from "@/components/layout/Sidebar";
import { Header } from "@/components/layout/Header";

interface AppShellProps {
  title: string;
  subtitle?: string;
  suppressAnomalyNotifications?: boolean;
  children: ReactNode;
}

/**
 * Top-level layout: sidebar + header + scrollable content area. Every page
 * component renders inside this shell rather than each page re-implementing
 * its own layout chrome.
 */
export function AppShell({
  title,
  subtitle,
  suppressAnomalyNotifications = false,
  children,
}: AppShellProps) {
  return (
    <div className="flex h-screen w-screen overflow-hidden bg-bg-main">
      <Sidebar />
      <div className="flex min-w-0 flex-1 flex-col">
        <Header
          title={title}
          subtitle={subtitle}
          suppressAnomalyNotifications={suppressAnomalyNotifications}
        />
        <main className="flex-1 overflow-y-auto p-6">{children}</main>
      </div>
    </div>
  );
}
