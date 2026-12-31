import { AlertTriangle } from "lucide-react";
import { PlaceholderPage } from "@/components/layout/PlaceholderPage";

export function IncidentsPage() {
  return (
    <PlaceholderPage
      title="Incidents"
      subtitle="Anomalies, incident lifecycle and audit history"
      icon={AlertTriangle}
      emptyTitle="Anomaly detection and incident management arrive in Phase 5"
      emptyDescription="Threshold and spike detection, incident correlation, acknowledge/investigate/resolve workflows and audit timelines are built in Phase 5."
    />
  );
}
