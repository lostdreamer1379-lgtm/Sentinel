import { useState } from "react";
import { NavLink } from "react-router-dom";
import { ShieldCheck, ChevronsLeft, ChevronsRight } from "lucide-react";
import clsx from "clsx";
import { NAV_ITEMS } from "@/components/layout/nav-items";
import { useAuth } from "@/auth/AuthContext";

/**
 * Persistent left sidebar. Collapse state is local component state —
 * deliberately not routed through global state or persisted, since it is a
 * pure viewport-density preference, not application data.
 */
export function Sidebar() {
  const { user } = useAuth();
  const [collapsed, setCollapsed] = useState(false);
  const visibleItems = NAV_ITEMS.filter((item) =>
    user?.role !== "VIEWER" || (item.path !== "/simulator" && item.path !== "/commands"));

  return (
    <aside
      className={clsx(
        "flex h-full flex-col border-r border-border bg-bg-sidebar transition-[width] duration-150",
        collapsed ? "w-[72px]" : "w-64",
      )}
    >
      <div className="flex h-16 items-center gap-2 border-b border-border px-4">
        <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-accent-primary/15 text-accent-primary">
          <ShieldCheck size={18} strokeWidth={2.2} />
        </div>
        {!collapsed && (
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold tracking-tight text-text-primary">Sentinel</p>
            <p className="truncate text-[11px] text-text-secondary">IoT Operations</p>
          </div>
        )}
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4">
        <p
          className={clsx(
            "mb-2 px-2 text-[10px] font-semibold uppercase tracking-wider text-text-secondary/70",
            collapsed && "sr-only",
          )}
        >
          Monitor
        </p>
        <ul className="space-y-1">
          {visibleItems.map((item) => (
            <li key={item.path}>
              <NavLink
                to={item.path}
                end={item.path === "/"}
                className={({ isActive }) =>
                  clsx(
                    "flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors",
                    isActive
                      ? "bg-accent-primary/12 text-accent-primary"
                      : "text-text-secondary hover:bg-bg-elevated hover:text-text-primary",
                  )
                }
              >
                <item.icon size={18} strokeWidth={2} className="shrink-0" />
                {!collapsed && <span className="truncate">{item.label}</span>}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>

      <div className="border-t border-border p-3">
        <button
          type="button"
          onClick={() => setCollapsed((c) => !c)}
          className="flex w-full items-center justify-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-text-secondary transition-colors hover:bg-bg-elevated hover:text-text-primary"
          aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
        >
          {collapsed ? <ChevronsRight size={16} /> : <ChevronsLeft size={16} />}
          {!collapsed && <span>Collapse</span>}
        </button>
      </div>
    </aside>
  );
}
