import {
  LayoutDashboard,
  Cpu,
  PlayCircle,
  Activity,
  AlertTriangle,
  BarChart3,
  Terminal,
  Settings,
  Radio,
  type LucideIcon,
} from "lucide-react";

export interface NavItem {
  label: string;
  path: string;
  icon: LucideIcon;
}

/**
 * The persistent sidebar's navigation, matching Section 4.5 of the product
 * brief plus the planned Hardware Integration page. Centralised here so the sidebar and any
 * future breadcrumb/page-title logic read from one list instead of two
 * components silently drifting out of sync.
 */
export const NAV_ITEMS: NavItem[] = [
  { label: "Dashboard", path: "/", icon: LayoutDashboard },
  { label: "Devices", path: "/devices", icon: Cpu },
  { label: "Hardware Integration", path: "/hardware", icon: Radio },
  { label: "Simulator", path: "/simulator", icon: PlayCircle },
  { label: "Telemetry", path: "/telemetry", icon: Activity },
  { label: "Incidents", path: "/incidents", icon: AlertTriangle },
  { label: "Analytics", path: "/analytics", icon: BarChart3 },
  { label: "Commands", path: "/commands", icon: Terminal },
  { label: "Settings", path: "/settings", icon: Settings },
];
