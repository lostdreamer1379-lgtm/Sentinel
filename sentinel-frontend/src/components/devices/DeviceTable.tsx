import { useEffect, useMemo, useRef, useState, type KeyboardEvent } from "react";
import { createPortal } from "react-dom";
import { ArrowUpDown, ChevronDown, ChevronLeft, ChevronRight, MoreVertical, Power, PowerOff, Archive } from "lucide-react";
import { DropdownSelect, type DropdownOption } from "@/components/ui/DropdownSelect";
import { DeviceStatusBadge } from "@/components/devices/DeviceStatusBadge";
import { DeviceHealthBreakdown } from "@/components/devices/DeviceHealthBreakdown";
import { useDeviceLifecycleActions } from "@/hooks/useDevices";
import { useAuth } from "@/auth/AuthContext";
import type { Device, DeviceStatus } from "@/types/device";

type SortKey = "name" | "status" | "updatedAt";

const PAGE_SIZE = 8;
const DEVICE_STATUS_OPTIONS: DropdownOption[] = [
  { value: "ALL", label: "All statuses" },
  { value: "PENDING", label: "Pending" },
  { value: "ONLINE", label: "Online" },
  { value: "OFFLINE", label: "Offline" },
  { value: "DISABLED", label: "Disabled" },
  { value: "ARCHIVED", label: "Archived" },
];

interface DeviceTableProps {
  devices: Device[];
}

export function DeviceTable({ devices }: DeviceTableProps) {
  const { user } = useAuth();
  const canManage = user?.role !== "VIEWER";
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<DeviceStatus | "ALL">("ALL");
  const [sortKey, setSortKey] = useState<SortKey>("updatedAt");
  const [sortDir, setSortDir] = useState<"asc" | "desc">("desc");
  const [page, setPage] = useState(1);

  const filtered = useMemo(() => {
    let result = devices;
    if (statusFilter !== "ALL") {
      result = result.filter((d) => d.status === statusFilter);
    }
    if (search.trim()) {
      const q = search.trim().toLowerCase();
      result = result.filter(
        (d) =>
          d.name.toLowerCase().includes(q) ||
          (d.location ?? "").toLowerCase().includes(q) ||
          d.tags.some((t) => t.toLowerCase().includes(q)),
      );
    }
    const sorted = [...result].sort((a, b) => {
      const comparison = sortKey === "name"
        ? a.name.localeCompare(b.name)
        : sortKey === "status"
          ? a.status.localeCompare(b.status)
          : new Date(a.updatedAt).getTime() - new Date(b.updatedAt).getTime();
      return sortDir === "asc" ? comparison : -comparison;
    });
    return sorted;
  }, [devices, search, statusFilter, sortKey, sortDir]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const currentPage = Math.min(page, totalPages);
  const pageItems = filtered.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE);

  function toggleSort(key: SortKey) {
    if (sortKey === key) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortKey(key);
      setSortDir("asc");
    }
    setPage(1);
  }

  return (
    <div>
      <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <input
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(1);
          }}
          placeholder="Search by name, location or tag..."
          className="w-full max-w-xs rounded-lg border border-border bg-bg-main px-3 py-2 text-sm text-text-primary placeholder:text-text-secondary/50 outline-none focus:border-accent-primary focus:ring-1 focus:ring-accent-primary"
        />
        <DropdownSelect
          ariaLabel="Filter devices by status"
          value={statusFilter}
          onValueChange={(value) => {
            setStatusFilter(value as DeviceStatus | "ALL");
            setPage(1);
          }}
          options={DEVICE_STATUS_OPTIONS}
          className="w-40"
        />
      </div>

      <div className="overflow-x-auto rounded-lg border border-border">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-border bg-bg-elevated/50 text-[11px] uppercase tracking-wide text-text-secondary">
              <SortableHeader label="Name" sortKey="name" activeKey={sortKey} dir={sortDir} onClick={toggleSort} />
              <th className="px-4 py-3 font-medium">Type</th>
              <th className="px-4 py-3 font-medium">Location</th>
              <th className="px-4 py-3 font-medium">Sensors</th>
              <SortableHeader label="Status" sortKey="status" activeKey={sortKey} dir={sortDir} onClick={toggleSort} />
              <SortableHeader label="Updated" sortKey="updatedAt" activeKey={sortKey} dir={sortDir} onClick={toggleSort} />
              {canManage && <th className="px-4 py-3 font-medium">
                <span className="sr-only">Actions</span>
              </th>}
            </tr>
          </thead>
          <tbody>
            {pageItems.length === 0 ? (
              <tr>
                <td colSpan={canManage ? 7 : 6} className="px-4 py-8 text-center text-xs text-text-secondary">
                  No devices match your filters.
                </td>
              </tr>
            ) : (
              pageItems.map((device) => <DeviceRowGroup key={device.id} device={device} canManage={canManage} />)
            )}
          </tbody>
        </table>
      </div>

      {totalPages > 1 && (
        <div className="mt-3 flex items-center justify-between text-xs text-text-secondary">
          <span>
            Page {currentPage} of {totalPages} ({filtered.length} device{filtered.length === 1 ? "" : "s"})
          </span>
          <div className="flex items-center gap-1">
            <button
              type="button"
              disabled={currentPage === 1}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
              className="rounded-lg p-1.5 hover:bg-bg-elevated disabled:opacity-30"
              aria-label="Previous page"
            >
              <ChevronLeft size={16} />
            </button>
            <button
              type="button"
              disabled={currentPage === totalPages}
              onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
              className="rounded-lg p-1.5 hover:bg-bg-elevated disabled:opacity-30"
              aria-label="Next page"
            >
              <ChevronRight size={16} />
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

function SortableHeader({
  label,
  sortKey,
  activeKey,
  dir,
  onClick,
}: {
  label: string;
  sortKey: SortKey;
  activeKey: SortKey;
  dir: "asc" | "desc";
  onClick: (key: SortKey) => void;
}) {
  const active = sortKey === activeKey;
  return (
    <th className="px-4 py-3 font-medium">
      <button
        type="button"
        onClick={() => onClick(sortKey)}
        className="flex items-center gap-1 hover:text-text-primary"
      >
        {label}
        <ArrowUpDown size={12} className={active ? "text-accent-primary" : "opacity-40"} />
        {active && <span className="sr-only">{dir === "asc" ? "ascending" : "descending"}</span>}
      </button>
    </th>
  );
}

function DeviceRowGroup({ device, canManage }: { device: Device; canManage: boolean }) {
  const [expanded, setExpanded] = useState(false);
  return (
    <>
      <DeviceRow device={device} expanded={expanded} canManage={canManage} onToggleExpand={() => setExpanded((e) => !e)} />
      {expanded && (
        <tr className="border-b border-border last:border-0">
          <td colSpan={canManage ? 7 : 6} className="p-0">
            <DeviceHealthBreakdown deviceId={device.id} />
          </td>
        </tr>
      )}
    </>
  );
}

function DeviceRow({
  device,
  expanded,
  canManage,
  onToggleExpand,
}: {
  device: Device;
  expanded: boolean;
  canManage: boolean;
  onToggleExpand: () => void;
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const [menuPosition, setMenuPosition] = useState<{ top: number; left: number } | null>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);
  const { enable, disable, archive } = useDeviceLifecycleActions(device.id);

  useEffect(() => {
    if (!menuOpen) return;

    function closeOnOutsidePointer(event: PointerEvent) {
      if (
        event.target instanceof Node &&
        !triggerRef.current?.contains(event.target) &&
        !menuRef.current?.contains(event.target)
      ) {
        setMenuOpen(false);
      }
    }

    function closeMenu() {
      setMenuOpen(false);
    }

    document.addEventListener("pointerdown", closeOnOutsidePointer);
    window.addEventListener("scroll", closeMenu, true);
    window.addEventListener("resize", closeMenu);
    return () => {
      document.removeEventListener("pointerdown", closeOnOutsidePointer);
      window.removeEventListener("scroll", closeMenu, true);
      window.removeEventListener("resize", closeMenu);
    };
  }, [menuOpen]);

  useEffect(() => {
    if (menuOpen && menuPosition) {
      menuRef.current?.querySelector<HTMLButtonElement>('[role="menuitem"]')?.focus();
    }
  }, [menuOpen, menuPosition]);

  function toggleMenu() {
    if (menuOpen) {
      setMenuOpen(false);
      setMenuPosition(null);
      return;
    }

    const bounds = triggerRef.current?.getBoundingClientRect();
    if (!bounds) return;
    const menuWidth = 176;
    const menuHeight = 112;
    const openAbove = window.innerHeight - bounds.bottom < menuHeight + 8;
    setMenuPosition({
      top: openAbove
        ? Math.max(8, bounds.top - menuHeight - 8)
        : Math.min(bounds.bottom + 8, window.innerHeight - menuHeight - 8),
      left: Math.max(8, Math.min(bounds.right - menuWidth, window.innerWidth - menuWidth - 8)),
    });
    setMenuOpen(true);
  }

  function handleMenuKeyDown(event: KeyboardEvent<HTMLDivElement>) {
    const items = Array.from(menuRef.current?.querySelectorAll<HTMLButtonElement>('[role="menuitem"]') ?? []);
    const currentIndex = items.findIndex((item) => item === document.activeElement);
    if (event.key === "Escape") {
      event.preventDefault();
      setMenuOpen(false);
      triggerRef.current?.focus();
    } else if (event.key === "ArrowDown" || event.key === "ArrowUp") {
      event.preventDefault();
      const direction = event.key === "ArrowDown" ? 1 : -1;
      const nextIndex = (currentIndex + direction + items.length) % items.length;
      items[nextIndex]?.focus();
    } else if (event.key === "Home") {
      event.preventDefault();
      items[0]?.focus();
    } else if (event.key === "End") {
      event.preventDefault();
      items[items.length - 1]?.focus();
    }
  }

  return (
    <tr className="border-b border-border last:border-0 hover:bg-bg-elevated/30">
      <td className="px-4 py-3">
        <button
          type="button"
          onClick={onToggleExpand}
          className="mb-0.5 flex items-center gap-1 text-left font-medium text-text-primary hover:text-accent-primary"
        >
          {expanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
          {device.name}
        </button>
        {device.tags.length > 0 && (
          <div className="mt-0.5 flex flex-wrap gap-1">
            {device.tags.map((tag) => (
              <span key={tag} className="rounded bg-bg-elevated px-1.5 py-0.5 text-[10px] text-text-secondary">
                {tag}
              </span>
            ))}
          </div>
        )}
      </td>
      <td className="px-4 py-3 text-text-secondary">{formatDeviceType(device.deviceType)}</td>
      <td className="px-4 py-3 text-text-secondary">{device.location || "—"}</td>
      <td className="px-4 py-3 text-text-secondary">{device.sensors.length}</td>
      <td className="px-4 py-3">
        <DeviceStatusBadge status={device.status} />
      </td>
      <td className="px-4 py-3 text-text-secondary">{new Date(device.updatedAt).toLocaleDateString()}</td>
      {canManage && <td className="relative px-4 py-3 text-right">
        <button
          ref={triggerRef}
          type="button"
          onClick={toggleMenu}
          className="rounded-lg p-1.5 text-text-secondary hover:bg-bg-elevated hover:text-text-primary"
          aria-label="Device actions"
          aria-haspopup="menu"
          aria-expanded={menuOpen}
        >
          <MoreVertical size={16} />
        </button>
        {menuOpen && menuPosition && createPortal(
          <div
            ref={menuRef}
            role="menu"
            aria-label={`${device.name} actions`}
            onKeyDown={handleMenuKeyDown}
            className="fixed z-[70] w-44 rounded-lg border border-border bg-bg-card py-1 shadow-xl"
            style={menuPosition}
          >
            {device.status === "DISABLED" || device.status === "PENDING" || device.status === "OFFLINE" ? (
              <MenuAction
                icon={Power}
                label="Enable"
                onClick={() => {
                  enable.mutate();
                  setMenuOpen(false);
                }}
              />
            ) : (
              <MenuAction
                icon={PowerOff}
                label="Disable"
                onClick={() => {
                  disable.mutate();
                  setMenuOpen(false);
                }}
              />
            )}
            {device.status !== "ARCHIVED" && (
              <MenuAction
                icon={Archive}
                label="Archive"
                danger
                onClick={() => {
                  if (confirm(`Archive "${device.name}"? This can be reviewed later but removes it from active monitoring.`)) {
                    archive.mutate();
                  }
                  setMenuOpen(false);
                }}
              />
            )}
          </div>,
          document.body,
        )}
      </td>}
    </tr>
  );
}

function MenuAction({
  icon: Icon,
  label,
  onClick,
  danger,
}: {
  icon: typeof Power;
  label: string;
  onClick: () => void;
  danger?: boolean;
}) {
  return (
    <button
      type="button"
      role="menuitem"
      onClick={onClick}
      className={`flex w-full items-center gap-2 px-3 py-2 text-left text-xs transition-colors hover:bg-bg-elevated ${
        danger ? "text-critical" : "text-text-primary"
      }`}
    >
      <Icon size={14} />
      {label}
    </button>
  );
}

function formatDeviceType(type: Device["deviceType"]): string {
  return type
    .toLowerCase()
    .split("_")
    .map((w) => w[0].toUpperCase() + w.slice(1))
    .join(" ");
}
