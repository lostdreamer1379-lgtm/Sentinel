import { lazy, Suspense } from "react";
import { BrowserRouter, Routes, Route } from "react-router-dom";
import { RequireAuth } from "@/auth/RequireAuth";

const DashboardPage = lazy(() => import("@/pages/DashboardPage").then((module) => ({ default: module.DashboardPage })));
const DevicesPage = lazy(() => import("@/pages/DevicesPage").then((module) => ({ default: module.DevicesPage })));
const HardwareIntegrationPage = lazy(() => import("@/pages/HardwareIntegrationPage").then((module) => ({ default: module.HardwareIntegrationPage })));
const SimulatorPage = lazy(() => import("@/pages/SimulatorPage").then((module) => ({ default: module.SimulatorPage })));
const TelemetryPage = lazy(() => import("@/pages/TelemetryPage").then((module) => ({ default: module.TelemetryPage })));
const IncidentsPage = lazy(() => import("@/pages/IncidentsPage").then((module) => ({ default: module.IncidentsPage })));
const AnalyticsPage = lazy(() => import("@/pages/AnalyticsPage").then((module) => ({ default: module.AnalyticsPage })));
const CommandsPage = lazy(() => import("@/pages/CommandsPage").then((module) => ({ default: module.CommandsPage })));
const SettingsPage = lazy(() => import("@/pages/SettingsPage").then((module) => ({ default: module.SettingsPage })));
const LoginPage = lazy(() => import("@/pages/LoginPage").then((module) => ({ default: module.LoginPage })));
const BootstrapAdminPage = lazy(() => import("@/pages/BootstrapAdminPage").then((module) => ({ default: module.BootstrapAdminPage })));

export function App() {
  return (
    <BrowserRouter>
      <Suspense fallback={<div className="grid min-h-screen place-items-center text-sm text-text-secondary">Loading Sentinel...</div>}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/bootstrap-admin" element={<BootstrapAdminPage />} />
          <Route element={<RequireAuth />}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/devices" element={<DevicesPage />} />
            <Route path="/hardware" element={<HardwareIntegrationPage />} />
            <Route path="/telemetry" element={<TelemetryPage />} />
            <Route path="/incidents" element={<IncidentsPage />} />
            <Route path="/analytics" element={<AnalyticsPage />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route element={<RequireAuth roles={["ADMIN", "OPERATOR"]} />}>
              <Route path="/simulator" element={<SimulatorPage />} />
              <Route path="/commands" element={<CommandsPage />} />
            </Route>
          </Route>
        </Routes>
      </Suspense>
    </BrowserRouter>
  );
}
