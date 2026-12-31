# Simulator Guide

1. Sign in as an `ADMIN` or `OPERATOR`.
2. Register a device and configure at least one sensor.
3. Open **Simulator**, create a simulation, choose its device/scenario and interval, then start it.
4. Pause, resume, or stop the simulation as needed. Generated readings use the shared telemetry processing pipeline and appear in **Telemetry**.
5. After a backend restart, persisted simulations previously marked `RUNNING` are reconciled and rescheduled. Paused, stopped, and failed simulations are not restarted automatically.
6. Use **Commands** for device command submissions and history. Commands are simulated operations; this project does not connect to physical hardware.

Telemetry ingestion has a bounded queue. During saturation, submissions can be rejected as backpressure; inspect processing metrics rather than assuming every generated reading was persisted.
