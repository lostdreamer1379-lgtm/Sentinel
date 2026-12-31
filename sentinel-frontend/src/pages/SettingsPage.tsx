import { Settings as SettingsIcon } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";

/**
 * Settings page. Unlike the other placeholder pages, this one shows real,
 * non-fabricated information available right now: the frontend's own build
 * configuration. Role-aware settings (per-user preferences, notification
 * rules) depend on the authentication system and arrive in Phase 7.
 */
export function SettingsPage() {
  const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

  return (
    <AppShell title="Settings" subtitle="Application configuration">
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader title="Connection" subtitle="How the frontend reaches the Sentinel backend" />
          <dl className="space-y-3 text-sm">
            <div className="flex items-center justify-between border-b border-border pb-2">
              <dt className="text-text-secondary">API base URL</dt>
              <dd className="font-mono text-xs text-text-primary">{apiBaseUrl}</dd>
            </div>
            <div className="flex items-center justify-between">
              <dt className="text-text-secondary">Frontend version</dt>
              <dd className="font-mono text-xs text-text-primary">0.1.0</dd>
            </div>
          </dl>
        </Card>

        <Card>
          <CardHeader title="Account & Roles" subtitle="Authentication and role-based access" />
          <EmptyState
            icon={SettingsIcon}
            title="Authentication arrives in Phase 7"
            description="ADMIN, OPERATOR and VIEWER roles, login, and role-aware navigation are implemented together with backend security in Phase 7."
          />
        </Card>
      </div>
    </AppShell>
  );
}
