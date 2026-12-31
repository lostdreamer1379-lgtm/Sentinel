import type { LucideIcon } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";

interface PlaceholderPageProps {
  title: string;
  subtitle: string;
  icon: LucideIcon;
  emptyTitle: string;
  emptyDescription: string;
}

/**
 * Shared shell for sections whose backend functionality has not been
 * implemented yet (Devices, Simulator, Telemetry, Incidents, Analytics,
 * Commands). Each page still gets real navigation, a real route and a real
 * page title — only the data is explicitly absent, per the Phase 1 rule
 * against filling unfinished pages with fake operational data.
 */
export function PlaceholderPage({ title, subtitle, icon, emptyTitle, emptyDescription }: PlaceholderPageProps) {
  return (
    <AppShell title={title} subtitle={subtitle}>
      <Card>
        <EmptyState icon={icon} title={emptyTitle} description={emptyDescription} />
      </Card>
    </AppShell>
  );
}
