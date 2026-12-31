import { useMemo, useState } from "react";
import { ArrowUpDown, ChevronDown, ChevronLeft, ChevronRight, MoreVertical, Power, PowerOff, Archive } from "lucide-react";
import { DeviceStatusBadge } from "@/components/devices/DeviceStatusBadge";
import { DeviceHealthBreakdown } from "@/components/devices/DeviceHealthBreakdown";
import { useDeviceLifecycleActions } from "@/hooks/useDevices";
import type { Device, DeviceStatus } from "@/types/device";

type SortKey = "name" | "status" | "updatedAt";

const PAGE_SIZE = 8;

interface DeviceTableProps {
  devices: Device[];
}

export function DeviceTable({ devices }: DeviceTableProps) {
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
      let comparison = 0;
      if (sortKey === "name") comparison = a.name.localeCompare(b.name);
      else if (sortKey === "status") comparison = a.status.localeCompare(b.status);
      else comparison = new Date(a.updatedAt).getTime() - new Date(b.updatedAt).getTime();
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
        <select
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value as DeviceStatus | "ALL");
            setPage(1);
          }}
          className="rounded-lg border border-border bg-bg-main px-3 py-2 text-sm text-text-primary outline-none focus:border-accent-primary focus:ring-1 focus:ring-accent-primary"
        >
          <option value="ALL">All statuses</option>
          <option value="PENDING">Pending</option>
          <option value="ONLINE">Online</option>
          <option value="OFFLINE">Offline</option>
          <option value="DISABLED">Disabled</option>
          <option value="ARCHIVED">Archived</option>
        </select>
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
              <th className="px-4 py-3 font-medium">
                <span className="sr-only">Actions</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {pageItems.length === 0 ? (
              <tr>
                <td colSpan={7} className="px-4 py-8 text-center text-xs text-text-secondary">
                  No devices match your filters.
                </td>
              </tr>
            ) : (
              pageItems.map((device) => <DeviceRowGroup key={device.id} device={device} />)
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

function DeviceRowGroup({ device }: { device: Device }) {
  const [expanded, setExpanded] = useState(false);
  return (
    <>
      <DeviceRow device={device} expanded={expanded} onToggleExpand={() => setExpanded((e) => !e)} />
      {expanded && (
        <tr className="border-b border-border last:border-0">
          <td colSpan={7} className="p-0">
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
  onToggleExpand,
}: {
  device: Device;
  expanded: boolean;
  onToggleExpand: () => void;
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const { enable, disable, archive } = useDeviceLifecycleActions(device.id);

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
      <td className="relative px-4 py-3 text-right">
        <button
          type="button"
          onClick={() => setMenuOpen((o) => !o)}
          className="rounded-lg p-1.5 text-text-secondary hover:bg-bg-elevated hover:text-text-primary"
          aria-label="Device actions"
        >
          <MoreVertical size={16} />
        </button>
        {menuOpen && (
          <div className="absolute right-4 top-10 z-10 w-44 rounded-lg border border-border bg-bg-elevated py-1 shadow-xl">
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
          </div>
        )}
      </td>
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
      onClick={onClick}
      className={`flex w-full items-center gap-2 px-3 py-2 text-left text-xs transition-colors hover:bg-bg-card ${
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
