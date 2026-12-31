import { BarChart3 } from "lucide-react";
import { PlaceholderPage } from "@/components/layout/PlaceholderPage";

export function AnalyticsPage() {
  return (
    <PlaceholderPage
      title="Analytics"
      subtitle="Fleet trends, uptime and incident statistics"
      icon={BarChart3}
      emptyTitle="Analytics arrive in Phase 7"
      emptyDescription="Fleet availability, uptime, incident frequency and severity distribution, backed entirely by persisted backend data, are built in Phase 7."
    />
  );
}
