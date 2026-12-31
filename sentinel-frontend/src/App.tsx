import { BrowserRouter, Routes, Route } from "react-router-dom";
import { DashboardPage } from "@/pages/DashboardPage";
import { DevicesPage } from "@/pages/DevicesPage";
import { SimulatorPage } from "@/pages/SimulatorPage";
import { TelemetryPage } from "@/pages/TelemetryPage";
import { IncidentsPage } from "@/pages/IncidentsPage";
import { AnalyticsPage } from "@/pages/AnalyticsPage";
import { CommandsPage } from "@/pages/CommandsPage";
import { SettingsPage } from "@/pages/SettingsPage";

export function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/devices" element={<DevicesPage />} />
        <Route path="/simulator" element={<SimulatorPage />} />
        <Route path="/telemetry" element={<TelemetryPage />} />
        <Route path="/incidents" element={<IncidentsPage />} />
        <Route path="/analytics" element={<AnalyticsPage />} />
        <Route path="/commands" element={<CommandsPage />} />
        <Route path="/settings" element={<SettingsPage />} />
      </Routes>
    </BrowserRouter>
  );
}
