import { useState } from "react";
import { Cpu, Plus } from "lucide-react";
import { useAuth } from "@/auth/AuthContext";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { Button } from "@/components/ui/Button";
import { Modal } from "@/components/ui/Modal";
import { DeviceTable } from "@/components/devices/DeviceTable";
import { DeviceRegistrationForm } from "@/components/devices/DeviceRegistrationForm";
import { useDevices } from "@/hooks/useDevices";

export function DevicesPage() {
  const { user } = useAuth();
  const canManage = user?.role !== "VIEWER";
  const { data: devices, isLoading, isError } = useDevices();
  const [registrationOpen, setRegistrationOpen] = useState(false);

  return (
    <AppShell title="Devices" subtitle="Register, configure and manage your IoT device fleet">
      <Card>
        <CardHeader
          title="Device Fleet"
          subtitle={devices ? `${devices.length} device${devices.length === 1 ? "" : "s"} registered` : undefined}
          action={canManage ? (
            <Button onClick={() => setRegistrationOpen(true)}>
              <Plus size={16} /> Register Device
            </Button>
          ) : undefined}
        />

        {isLoading && <p className="py-8 text-center text-xs text-text-secondary">Loading devices...</p>}

        {isError && (
          <EmptyState
            icon={Cpu}
            title="Could not load devices"
            description="The backend may not be running, or PostgreSQL may not be reachable. See LOCAL_SETUP_GUIDE.md."
          />
        )}

        {devices && devices.length === 0 && (
          <EmptyState
            icon={Cpu}
            title="No devices registered yet"
            description={canManage ? "Register your first virtual device and configure its sensors to get started." : "No devices have been registered yet."}
            action={canManage ? <Button onClick={() => setRegistrationOpen(true)}>Register your first device</Button> : undefined}
          />
        )}

        {devices && devices.length > 0 && <DeviceTable devices={devices} />}
      </Card>

      {canManage && <Modal open={registrationOpen} onClose={() => setRegistrationOpen(false)} title="Register New Device">
        <DeviceRegistrationForm onSuccess={() => setRegistrationOpen(false)} onCancel={() => setRegistrationOpen(false)} />
      </Modal>}
    </AppShell>
  );
}
