import { Radio } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card } from "@/components/ui/Card";

const plannedWork = [
  {
    title: "Secure device provisioning",
    description: "Issue, rotate, and revoke device-scoped credentials without sharing a user login.",
  },
  {
    title: "Physical telemetry ingestion",
    description: "Accept authenticated readings through the shared validation and processing pipeline.",
  },
  {
    title: "Hardware command delivery",
    description: "Deliver supported commands and report device acknowledgments and failures honestly.",
  },
];

export function HardwareIntegrationPage() {
  return (
    <AppShell title="Hardware Integration" subtitle="Physical-device connectivity — future implementation">
      <Card>
        <div className="mb-5 flex items-start gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-warning/10 text-warning">
            <Radio size={20} />
          </div>
          <div>
            <span className="inline-flex rounded-full border border-warning/30 bg-warning/10 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wide text-warning">
              Future implementation
            </span>
            <h2 className="mt-2 text-base font-semibold text-text-primary">Physical devices are not connected</h2>
            <p className="mt-1 max-w-2xl text-sm leading-relaxed text-text-secondary">
              This page is a roadmap placeholder. Registering a device here does not connect hardware, and no
              physical-device telemetry or commands are available yet. Simulator-generated data continues to work.
            </p>
          </div>
        </div>

        <h3 className="mb-3 text-xs font-semibold uppercase tracking-wide text-text-secondary">Planned capabilities</h3>
        <div className="grid gap-3 md:grid-cols-3">
          {plannedWork.map((item) => (
            <section key={item.title} className="rounded-lg border border-border bg-bg-main/50 p-4">
              <h4 className="text-sm font-medium text-text-primary">{item.title}</h4>
              <p className="mt-1.5 text-xs leading-relaxed text-text-secondary">{item.description}</p>
            </section>
          ))}
        </div>

        <p className="mt-5 text-xs text-text-secondary">
          Implementation specification: <code className="rounded bg-bg-elevated px-1.5 py-1 text-text-primary">docs/PHYSICAL_HARDWARE_INTEGRATION.md</code>
        </p>
      </Card>
    </AppShell>
  );
}
