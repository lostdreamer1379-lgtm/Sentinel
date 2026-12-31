import { LogOut, UserCircle } from "lucide-react";
import { NotificationBell } from "@/components/layout/NotificationBell";
import { StatusDot } from "@/components/ui/StatusDot";
import { usePlatformStatus } from "@/hooks/usePlatformStatus";
import { useAuth } from "@/auth/AuthContext";

interface HeaderProps {
  title: string;
  subtitle?: string;
  suppressAnomalyNotifications: boolean;
}

/**
 * Page header: title/subtitle are supplied by each page (Section 4.5 calls
 * for "page titles" and "contextual actions" per page). The connection
 * indicator on the right reflects the real result of polling the backend's
 * status endpoint — not a static decoration — so if the backend is down,
 * the operator sees that immediately rather than a dashboard quietly
 * showing stale or fabricated numbers.
 */
export function Header({ title, subtitle, suppressAnomalyNotifications }: HeaderProps) {
  const { data, isError, isLoading } = usePlatformStatus();
  const { user, logout } = useAuth();

  const connectionTone = isLoading ? "neutral" : isError ? "critical" : "success";
  const connectionLabel = isLoading ? "Connecting..." : isError ? "Backend unreachable" : "Backend connected";

  return (
    <header className="flex h-16 shrink-0 items-center justify-between border-b border-border bg-bg-main px-6">
      <div className="min-w-0">
        <h1 className="truncate text-lg font-semibold tracking-tight text-text-primary">{title}</h1>
        {subtitle && <p className="truncate text-xs text-text-secondary">{subtitle}</p>}
      </div>

      <div className="flex items-center gap-4">
        <div className="hidden items-center gap-2 rounded-full border border-border bg-bg-card px-3 py-1.5 sm:flex">
          <StatusDot tone={connectionTone} pulse={connectionTone === "success"} />
          <span className="text-xs font-medium text-text-secondary">{connectionLabel}</span>
          {data && <span className="text-[10px] text-text-secondary/60">· v{data.version}</span>}
        </div>

        <NotificationBell
          username={user?.username}
          suppressAnomalyNotifications={suppressAnomalyNotifications}
        />

        <div className="hidden items-center gap-2 text-right sm:block">
          <p className="text-xs font-medium text-text-primary">{user?.username}</p>
          <p className="text-[10px] text-text-secondary">{user?.role}</p>
        </div>
        <UserCircle size={22} className="text-text-secondary" />
        <button type="button" onClick={logout}
          className="rounded-lg p-2 text-text-secondary transition-colors hover:bg-bg-elevated hover:text-text-primary"
          aria-label="Sign out" title="Sign out">
          <LogOut size={17} />
        </button>
      </div>
    </header>
  );
}
