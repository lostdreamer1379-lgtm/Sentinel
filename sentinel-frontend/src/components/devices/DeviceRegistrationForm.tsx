import { useState } from "react";
import { Plus } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { FormField, inputClassName } from "@/components/ui/FormField";
import { SensorDraftRow } from "@/components/devices/SensorDraftRow";
import { createEmptySensorDraft, DEVICE_TYPE_OPTIONS, parseOptionalNumber, type SensorDraft } from "@/components/devices/sensor-draft";
import { useRegisterDevice } from "@/hooks/useDevices";
import { addSensor } from "@/lib/devices";
import { useQueryClient } from "@tanstack/react-query";
import type { DeviceType } from "@/types/device";
import { ApiError } from "@/lib/api";

interface DeviceRegistrationFormProps {
  onSuccess: () => void;
  onCancel: () => void;
}

/**
 * Registers a device, then attaches each configured sensor via sequential
 * POST /api/v1/devices/{id}/sensors calls. If a sensor attach fails partway
 * through, the device itself has already been created successfully — the
 * form surfaces that explicitly (it does not pretend the whole operation
 * rolled back) rather than claiming a generic failure, since the device
 * does exist and is visible on the Devices page either way.
 */
export function DeviceRegistrationForm({ onSuccess, onCancel }: DeviceRegistrationFormProps) {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [deviceType, setDeviceType] = useState<DeviceType>("SENSOR_NODE");
  const [location, setLocation] = useState("");
  const [tagsInput, setTagsInput] = useState("");
  const [sensorDrafts, setSensorDrafts] = useState<SensorDraft[]>([]);
  const [formError, setFormError] = useState<string | null>(null);
  const [partialFailure, setPartialFailure] = useState<string | null>(null);

  const registerDevice = useRegisterDevice();
  const queryClient = useQueryClient();

  function addSensorDraft() {
    setSensorDrafts((prev) => [...prev, createEmptySensorDraft()]);
  }

  function updateSensorDraft(index: number, updated: SensorDraft) {
    setSensorDrafts((prev) => prev.map((d, i) => (i === index ? updated : d)));
  }

  function removeSensorDraft(index: number) {
    setSensorDrafts((prev) => prev.filter((_, i) => i !== index));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setFormError(null);
    setPartialFailure(null);

    if (!name.trim()) {
      setFormError("Device name is required.");
      return;
    }

    const tags = tagsInput
      .split(",")
      .map((t) => t.trim())
      .filter(Boolean);

    try {
      const device = await registerDevice.mutateAsync({
        name: name.trim(),
        description: description.trim() || null,
        deviceType,
        location: location.trim() || null,
        tags,
      });

      let sensorFailureMessage: string | null = null;
      for (const draft of sensorDrafts) {
        if (!draft.name.trim()) continue;
        try {
          await addSensor(device.id, {
            name: draft.name.trim(),
            metricType: draft.metricType,
            unit: draft.unit.trim() || null,
            dataType: draft.dataType,
            minimumValue: parseOptionalNumber(draft.minimumValue),
            maximumValue: parseOptionalNumber(draft.maximumValue),
            warningThreshold: parseOptionalNumber(draft.warningThreshold),
            criticalThreshold: parseOptionalNumber(draft.criticalThreshold),
          });
        } catch (sensorErr) {
          const message = sensorErr instanceof ApiError ? sensorErr.message : "Failed to add sensor";
          sensorFailureMessage = `Device "${device.name}" was created, but sensor "${draft.name}" could not be added: ${message}. You can add it from the device detail view.`;
        }
      }

      queryClient.invalidateQueries({ queryKey: ["devices"] });

      if (sensorFailureMessage) {
        setPartialFailure(sensorFailureMessage);
      } else {
        onSuccess();
      }
    } catch (err) {
      const message = err instanceof ApiError ? err.message : "Failed to register device.";
      setFormError(message);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {formError && (
        <div className="rounded-lg border border-critical/30 bg-critical/10 px-3 py-2 text-xs text-critical">
          {formError}
        </div>
      )}
      {partialFailure && (
        <div className="rounded-lg border border-warning/30 bg-warning/10 px-3 py-2 text-xs text-warning">
          {partialFailure}
        </div>
      )}

      <FormField label="Device name" htmlFor="device-name" required>
        <input
          id="device-name"
          value={name}
          onChange={(e) => setName(e.target.value)}
          className={inputClassName}
          placeholder="e.g. Weather Station Alpha"
        />
      </FormField>

      <FormField label="Description" htmlFor="device-description">
        <textarea
          id="device-description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          className={inputClassName}
          rows={2}
          placeholder="Optional"
        />
      </FormField>

      <div className="grid grid-cols-2 gap-3">
        <FormField label="Device type" htmlFor="device-type" required>
          <select
            id="device-type"
            value={deviceType}
            onChange={(e) => setDeviceType(e.target.value as DeviceType)}
            className={inputClassName}
          >
            {DEVICE_TYPE_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </FormField>

        <FormField label="Location" htmlFor="device-location">
          <input
            id="device-location"
            value={location}
            onChange={(e) => setLocation(e.target.value)}
            className={inputClassName}
            placeholder="e.g. Rooftop / Building A"
          />
        </FormField>
      </div>

      <FormField label="Tags" htmlFor="device-tags" hint="Comma-separated">
        <input
          id="device-tags"
          value={tagsInput}
          onChange={(e) => setTagsInput(e.target.value)}
          className={inputClassName}
          placeholder="outdoor, rooftop"
        />
      </FormField>

      <div>
        <div className="mb-2 flex items-center justify-between">
          <span className="text-xs font-medium text-text-secondary">Sensors</span>
          <button
            type="button"
            onClick={addSensorDraft}
            className="flex items-center gap-1 text-xs font-medium text-accent-primary hover:text-accent-primary/80"
          >
            <Plus size={14} /> Add sensor
          </button>
        </div>
        {sensorDrafts.length === 0 ? (
          <p className="rounded-lg border border-dashed border-border px-3 py-4 text-center text-xs text-text-secondary">
            No sensors configured yet. You can add sensors now or after registering the device.
          </p>
        ) : (
          <div className="space-y-2">
            {sensorDrafts.map((draft, index) => (
              <SensorDraftRow
                key={draft.draftId}
                draft={draft}
                onChange={(updated) => updateSensorDraft(index, updated)}
                onRemove={() => removeSensorDraft(index)}
              />
            ))}
          </div>
        )}
      </div>

      <div className="flex justify-end gap-2 border-t border-border pt-4">
        <Button type="button" variant="ghost" onClick={onCancel}>
          Cancel
        </Button>
        <Button type="submit" loading={registerDevice.isPending}>
          Register device
        </Button>
      </div>
    </form>
  );
}
