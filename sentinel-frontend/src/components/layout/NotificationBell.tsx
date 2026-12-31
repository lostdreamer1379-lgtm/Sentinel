import { useEffect, useMemo, useRef, useState } from "react";
import { Bell, Check, Trash2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useDevices } from "@/hooks/useDevices";
import { useAnomalies } from "@/hooks/useIncidents";
import type { Anomaly } from "@/types/incident";

interface NotificationBellProps {
  username?: string;
  suppressAnomalyNotifications: boolean;
}

interface AnomalyNotification {
  id: string;
  severity: Anomaly["severity"];
  title: string;
  detail: string;
  occurrenceCount: number;
  occurredAt: string;
  read: boolean;
}

const NOTIFICATION_KEY_PREFIX = "sentinel.anomaly-notifications.";
const ACTIVE_VIEW_KEY_PREFIX = "sentinel.active-view.";
const ACTIVE_VIEW_TTL_MS = 15_000;

export function NotificationBell({ username, suppressAnomalyNotifications }: NotificationBellProps) {
  const navigate = useNavigate();
  const { data: anomalies, isError } = useAnomalies({ active: true }, true, 15_000);
  const { data: devices } = useDevices();
  const [open, setOpen] = useState(false);
  const [notifications, setNotifications] = useState<AnomalyNotification[]>([]);
  const [tabId, setTabId] = useState<string>();
  const seenRef = useRef<Map<string, string> | null>(null);
  const notificationKey = useMemo(
    () => `${NOTIFICATION_KEY_PREFIX}${encodeURIComponent(username ?? "anonymous")}`,
    [username],
  );
  const activeViewKey = tabId ? `${ACTIVE_VIEW_KEY_PREFIX}${tabId}` : undefined;

  useEffect(() => {
    setTabId(getTabId());
  }, []);

  useEffect(() => {
    setNotifications(readNotifications(notificationKey));
    const handleStorage = (event: StorageEvent) => {
      if (event.key === notificationKey) {
        setNotifications(readNotifications(notificationKey));
      }
    };
    window.addEventListener("storage", handleStorage);
    return () => window.removeEventListener("storage", handleStorage);
  }, [notificationKey]);

  useEffect(() => {
    if (!activeViewKey) return;
    const publishView = () => {
      const active = document.visibilityState === "visible" && document.hasFocus();
      localStorage.setItem(activeViewKey, `${suppressAnomalyNotifications ? "incidents" : "other"}|${active ? "1" : "0"}|${Date.now()}`);
    };
    publishView();
    window.addEventListener("focus", publishView);
    window.addEventListener("blur", publishView);
    document.addEventListener("visibilitychange", publishView);
    const heartbeat = window.setInterval(publishView, 5_000);
    return () => {
      window.clearInterval(heartbeat);
      window.removeEventListener("focus", publishView);
      window.removeEventListener("blur", publishView);
      document.removeEventListener("visibilitychange", publishView);
      localStorage.removeItem(activeViewKey);
    };
  }, [activeViewKey, suppressAnomalyNotifications]);

  useEffect(() => {
    if (!anomalies) return;
    const current = new Map(anomalies.map((anomaly) => [
      anomaly.id,
      `${anomaly.occurrenceCount}:${anomaly.lastDetectedAt}`,
    ]));
    const previous = seenRef.current;
    seenRef.current = current;
    if (!previous || suppressAnomalyNotifications || hasFocusedIncidentsView()) return;

    for (const anomaly of anomalies) {
      const marker = current.get(anomaly.id);
      if (!marker || previous.get(anomaly.id) === marker) continue;
      const notification = createNotification(anomaly, devices ?? []);
      const existing = readNotifications(notificationKey);
      if (existing.some((item) => item.id === notification.id)) continue;
      saveNotifications(notificationKey, [notification, ...existing].slice(0, 50));
      setNotifications([notification, ...existing].slice(0, 50));
    }
  }, [anomalies, devices, notificationKey, suppressAnomalyNotifications]);

  const unreadCount = notifications.filter((notification) => !notification.read).length;

  function markAllRead() {
    const updated = notifications.map((notification) => ({ ...notification, read: true }));
    saveNotifications(notificationKey, updated);
    setNotifications(updated);
  }

  function clearNotifications() {
    saveNotifications(notificationKey, []);
    setNotifications([]);
  }

  function openAnomaly(notification: AnomalyNotification) {
    const updated = notifications.map((item) => item.id === notification.id ? { ...item, read: true } : item);
    saveNotifications(notificationKey, updated);
    setNotifications(updated);
    setOpen(false);
    navigate("/incidents");
  }

  return (
    <div className="relative">
      <button
        type="button"
        className="relative rounded-lg p-2 text-text-secondary transition-colors hover:bg-bg-elevated hover:text-text-primary"
        aria-label={unreadCount ? `Notifications, ${unreadCount} unread` : "Notifications"}
        aria-expanded={open}
        onClick={() => setOpen((value) => !value)}
      >
        <Bell size={18} />
        {unreadCount > 0 && (
          <span className="absolute -right-0.5 -top-0.5 min-w-4 rounded-full bg-critical px-1 text-center text-[9px] font-bold leading-4 text-white">
            {unreadCount > 99 ? "99+" : unreadCount}
          </span>
        )}
      </button>
      {open && (
        <div
          role="dialog"
          aria-label="Anomaly notifications"
          className="absolute right-0 top-full z-50 mt-2 max-h-[min(70vh,34rem)] w-[min(90vw,26rem)] overflow-hidden rounded-xl border border-border bg-bg-card shadow-2xl"
        >
          <div className="flex items-center justify-between border-b border-border px-4 py-3">
            <div>
              <h2 className="text-sm font-semibold text-text-primary">Anomaly notifications</h2>
              <p className="text-[10px] text-text-secondary">New detections outside the Incidents view</p>
            </div>
            <div className="flex items-center gap-1">
              <button
                type="button"
                aria-label="Mark all notifications read"
                title="Mark all read"
                disabled={unreadCount === 0}
                onClick={markAllRead}
                className="rounded-md p-2 text-text-secondary hover:bg-bg-elevated hover:text-text-primary disabled:opacity-40"
              >
                <Check size={15} />
              </button>
              <button
                type="button"
                aria-label="Clear notifications"
                title="Clear notifications"
                disabled={notifications.length === 0}
                onClick={clearNotifications}
                className="rounded-md p-2 text-text-secondary hover:bg-bg-elevated hover:text-text-primary disabled:opacity-40"
              >
                <Trash2 size={15} />
              </button>
            </div>
          </div>
          <div className="max-h-[calc(min(70vh,34rem)-3.5rem)] overflow-y-auto">
            {isError && (
              <p role="alert" className="m-3 rounded-lg border border-critical/30 bg-critical/10 p-3 text-xs text-critical">
                Could not check for new anomalies. Check the backend connection.
              </p>
            )}
            {notifications.length === 0 && !isError && (
              <p className="px-4 py-8 text-center text-xs text-text-secondary">No anomaly notifications yet.</p>
            )}
            {notifications.map((notification) => (
              <button
                key={notification.id}
                type="button"
                onClick={() => openAnomaly(notification)}
                className={`block w-full border-b border-border px-4 py-3 text-left transition-colors last:border-b-0 hover:bg-bg-elevated ${
                  notification.read ? "opacity-75" : "bg-accent-primary/5"
                }`}
              >
                <div className="flex items-start justify-between gap-3">
                  <p className="text-xs font-semibold text-text-primary">{notification.title}</p>
                  <span className={`shrink-0 rounded px-1.5 py-0.5 text-[9px] font-semibold ${
                    notification.severity === "CRITICAL" ? "bg-critical/15 text-critical" : "bg-warning/15 text-warning"
                  }`}>
                    {notification.severity}
                  </span>
                </div>
                <p className="mt-1 text-[11px] leading-relaxed text-text-secondary">{notification.detail}</p>
                <p className="mt-2 text-[10px] text-text-secondary/70">
                  {notification.occurrenceCount} occurrence{notification.occurrenceCount === 1 ? "" : "s"} ·{" "}
                  {new Date(notification.occurredAt).toLocaleString()}
                </p>
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

function createNotification(anomaly: Anomaly, devices: ReturnType<typeof useDevices>["data"]): AnomalyNotification {
  const device = devices?.find((item) => item.id === anomaly.deviceId);
  const sensor = anomaly.sensorId
    ? device?.sensors.find((item) => item.id === anomaly.sensorId)
    : undefined;
  const deviceName = device?.name ?? `Device ${anomaly.deviceId.slice(0, 8)}`;
  const sensorName = sensor?.name ?? (anomaly.sensorId ? `Sensor ${anomaly.sensorId.slice(0, 8)}` : "Device health");
  const measurement = anomaly.observedValue === null
    ? "No sensor value"
    : `Observed ${anomaly.observedValue.toLocaleString()}${sensor?.unit ? ` ${sensor.unit}` : ""}`;
  const expected = anomaly.expectedRange ? `; expected ${anomaly.expectedRange}` : "";
  const id = `${anomaly.id}:${anomaly.occurrenceCount}:${anomaly.lastDetectedAt}`;

  return {
    id,
    severity: anomaly.severity,
    title: `${formatLabel(anomaly.rule)} anomaly on ${deviceName}`,
    detail: `${sensorName} · ${measurement}${expected}. ${anomaly.explanation}`,
    occurrenceCount: anomaly.occurrenceCount,
    occurredAt: anomaly.lastDetectedAt,
    read: false,
  };
}

function formatLabel(value: string): string {
  return value.toLowerCase().replaceAll("_", " ").replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function getTabId(): string {
  const storageKey = "sentinel.notification-tab-id";
  const existing = sessionStorage.getItem(storageKey);
  if (existing) return existing;
  const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  sessionStorage.setItem(storageKey, id);
  return id;
}

function hasFocusedIncidentsView(): boolean {
  const now = Date.now();
  for (let index = 0; index < localStorage.length; index += 1) {
    const key = localStorage.key(index);
    if (!key?.startsWith(ACTIVE_VIEW_KEY_PREFIX)) continue;
    const value = localStorage.getItem(key);
    if (!value) continue;
    const [route, active, timestampValue] = value.split("|");
    const timestamp = Number(timestampValue);
    if (!Number.isFinite(timestamp) || now - timestamp > ACTIVE_VIEW_TTL_MS) {
      localStorage.removeItem(key);
      index -= 1;
      continue;
    }
    if (route === "incidents" && active === "1") return true;
  }
  return false;
}

function readNotifications(key: string): AnomalyNotification[] {
  const serialized = localStorage.getItem(key);
  if (!serialized) return [];
  try {
    const parsed: unknown = JSON.parse(serialized);
    if (Array.isArray(parsed)) {
      const valid = parsed.filter(isAnomalyNotification);
      if (valid.length !== parsed.length) {
        console.error("Invalid anomaly notification entries; removing them from the cache.");
        saveNotifications(key, valid);
      }
      return valid;
    }
    console.error("Invalid anomaly notification cache; clearing it.");
  } catch (error) {
    console.error("Could not read anomaly notification cache; clearing it.", error);
  }
  localStorage.removeItem(key);
  return [];
}

function isAnomalyNotification(value: unknown): value is AnomalyNotification {
  if (typeof value !== "object" || value === null) return false;
  const notification = value as Record<string, unknown>;
  return typeof notification.id === "string"
    && (notification.severity === "WARNING" || notification.severity === "CRITICAL")
    && typeof notification.title === "string"
    && typeof notification.detail === "string"
    && typeof notification.occurrenceCount === "number"
    && typeof notification.occurredAt === "string"
    && typeof notification.read === "boolean";
}

function saveNotifications(key: string, notifications: AnomalyNotification[]) {
  localStorage.setItem(key, JSON.stringify(notifications));
}
