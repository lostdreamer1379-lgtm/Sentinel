import { useState, type FormEvent } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Settings as SettingsIcon, UserPlus } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { Button } from "@/components/ui/Button";
import { DropdownSelect } from "@/components/ui/DropdownSelect";
import { FormField, inputClassName } from "@/components/ui/FormField";
import { useAuth } from "@/auth/AuthContext";
import * as authApi from "@/lib/auth";
import type { UserRole } from "@/types/auth";

const roles: UserRole[] = ["ADMIN", "OPERATOR", "VIEWER"];

export function SettingsPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<UserRole>("VIEWER");

  const users = useQuery({
    queryKey: ["users"],
    queryFn: authApi.listUsers,
    enabled: user?.role === "ADMIN",
  });
  const audit = useQuery({
    queryKey: ["audit-events"],
    queryFn: () => authApi.fetchAuditEvents(),
    enabled: user?.role === "ADMIN",
    refetchInterval: 30_000,
  });
  const create = useMutation({
    mutationFn: () => authApi.createUser(username, password, role),
    onSuccess: async () => {
      setUsername("");
      setPassword("");
      await queryClient.invalidateQueries({ queryKey: ["users"] });
    },
  });
  const update = useMutation({
    mutationFn: ({ id, changes }: { id: string; changes: { role?: UserRole; enabled?: boolean } }) =>
      authApi.updateUser(id, changes),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["users"] }),
  });

  function handleCreate(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }

  return (
    <AppShell title="Settings" subtitle="Connection and account administration">
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader title="Connection" subtitle="How the frontend reaches the Sentinel backend" />
          <dl className="space-y-3 text-sm">
            <div className="flex items-center justify-between border-b border-border pb-2">
              <dt className="text-text-secondary">API base URL</dt>
              <dd className="font-mono text-xs text-text-primary">{apiBaseUrl}</dd>
            </div>
            <div className="flex items-center justify-between">
              <dt className="text-text-secondary">Signed in as</dt>
              <dd className="font-mono text-xs text-text-primary">{user?.username} · {user?.role}</dd>
            </div>
          </dl>
        </Card>

        <Card>
          <CardHeader title="Access model" subtitle="Role-aware permissions enforced by the API" />
          <div className="space-y-2 text-xs text-text-secondary">
            <p><span className="font-semibold text-text-primary">ADMIN</span> — manage accounts and all operations.</p>
            <p><span className="font-semibold text-text-primary">OPERATOR</span> — operate devices, simulations, commands and incidents.</p>
            <p><span className="font-semibold text-text-primary">VIEWER</span> — read-only access to fleet, telemetry, incidents and analytics.</p>
          </div>
        </Card>
      </div>

      {user?.role === "ADMIN" ? (
        <>
        <div className="mt-4 grid grid-cols-1 gap-4 xl:grid-cols-[minmax(280px,0.7fr)_minmax(0,1.3fr)]">
          <Card>
            <CardHeader title="Create user" subtitle="Passwords are BCrypt-hashed before storage" />
            <form onSubmit={handleCreate} className="space-y-3">
              <FormField label="Username" htmlFor="user-username">
                <input id="user-username" required minLength={3} value={username}
                  onChange={(event) => setUsername(event.target.value)} className={inputClassName} />
              </FormField>
              <FormField label="Temporary password (12+ characters)" htmlFor="user-password">
                <input id="user-password" type="password" required minLength={12} value={password}
                  onChange={(event) => setPassword(event.target.value)} className={inputClassName} />
              </FormField>
              <FormField label="Role" htmlFor="user-role">
                <DropdownSelect id="user-role" ariaLabel="Role" value={role}
                  onValueChange={(value) => setRole(value as UserRole)}
                  options={roles.map((item) => ({ value: item, label: item }))} />
              </FormField>
              {create.isError && <p role="alert" className="text-xs text-critical">{create.error.message}</p>}
              <Button type="submit" loading={create.isPending}><UserPlus size={15} /> Create account</Button>
            </form>
          </Card>

          <Card>
            <CardHeader title="User access" subtitle="Changes take effect for new access tokens" />
            {users.isLoading && <p className="py-6 text-center text-xs text-text-secondary">Loading users...</p>}
            {users.isError && <EmptyState icon={SettingsIcon} title="Could not load users" description={users.error.message} />}
            {users.data && (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead><tr className="border-b border-border text-text-secondary">
                    <th className="px-2 py-2">Username</th><th className="px-2 py-2">Role</th><th className="px-2 py-2">State</th>
                  </tr></thead>
                  <tbody>{users.data.map((account) => (
                    <tr key={account.id} className="border-b border-border/60 last:border-0">
                      <td className="px-2 py-2.5 text-text-primary">{account.username}{account.id === user.id ? " (you)" : ""}</td>
                      <td className="px-2 py-2.5">
                        <DropdownSelect ariaLabel={`Role for ${account.username}`} value={account.role}
                          onValueChange={(value) => update.mutate({ id: account.id, changes: { role: value as UserRole } })}
                          className="min-w-28"
                          options={roles.map((item) => ({ value: item, label: item }))} />
                      </td>
                      <td className="px-2 py-2.5">
                        <Button variant={account.enabled ? "secondary" : "ghost"}
                          disabled={account.id === user.id}
                          onClick={() => update.mutate({ id: account.id, changes: { enabled: !account.enabled } })}>
                          {account.enabled ? "Enabled" : "Disabled"}
                        </Button>
                      </td>
                    </tr>
                  ))}</tbody>
                </table>
                {update.isError && <p role="alert" className="mt-3 text-xs text-critical">{update.error.message}</p>}
              </div>
            )}
          </Card>
        </div>
        <Card className="mt-4">
          <CardHeader title="Recent audit events" subtitle="Administrative and state-changing API activity" />
          {audit.isLoading && <p className="py-5 text-center text-xs text-text-secondary">Loading audit history...</p>}
          {audit.isError && <p role="alert" className="text-xs text-critical">{audit.error.message}</p>}
          {audit.data && (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead><tr className="border-b border-border text-text-secondary">
                  <th className="px-2 py-2">Time</th><th className="px-2 py-2">Actor</th>
                  <th className="px-2 py-2">Action</th><th className="px-2 py-2">Resource</th><th className="px-2 py-2">Outcome</th>
                </tr></thead>
                <tbody>{audit.data.map((event) => (
                  <tr key={event.id} className="border-b border-border/60 last:border-0">
                    <td className="whitespace-nowrap px-2 py-2 text-text-secondary">{new Date(event.occurredAt).toLocaleString()}</td>
                    <td className="px-2 py-2 text-text-primary">{event.actor ?? "anonymous"}</td>
                    <td className="px-2 py-2 text-text-secondary">{event.action}</td>
                    <td className="max-w-sm truncate px-2 py-2 text-text-secondary">{event.resource}</td>
                    <td className={event.outcome === "SUCCESS" ? "px-2 py-2 text-success" : "px-2 py-2 text-critical"}>{event.outcome}</td>
                  </tr>
                ))}</tbody>
              </table>
            </div>
          )}
        </Card>
        </>
      ) : (
        <div className="mt-4">
          <EmptyState icon={SettingsIcon} title="Administrator settings"
            description="User provisioning and role changes are available to administrators." />
        </div>
      )}
    </AppShell>
  );
}
