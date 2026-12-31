import { Terminal } from "lucide-react";
import { PlaceholderPage } from "@/components/layout/PlaceholderPage";

export function CommandsPage() {
  return (
    <PlaceholderPage
      title="Commands"
      subtitle="Simulated device command execution and history"
      icon={Terminal}
      emptyTitle="Device commands arrive in Phase 6"
      emptyDescription="Simulated commands (restart, change interval, enable/disable sensor, diagnostics) and their accepted/executed/failed/timed-out lifecycle are built in Phase 6."
    />
  );
}
