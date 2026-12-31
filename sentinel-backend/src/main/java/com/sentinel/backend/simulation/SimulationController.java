package com.sentinel.backend.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.simulation.CreateSimulationCommand;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/**
 * REST controller implementing the simulation contract from the product
 * brief's Section 8:
 * <pre>
 * POST /api/v1/simulations
 * GET  /api/v1/simulations
 * GET  /api/v1/simulations/{id}
 * POST /api/v1/simulations/{id}/start
 * POST /api/v1/simulations/{id}/pause
 * POST /api/v1/simulations/{id}/resume
 * POST /api/v1/simulations/{id}/stop
 * </pre>
 * Plus a scenario-change endpoint (Section 5.9's "Change simulation
 * scenario" command, exposed here rather than deferred to Phase 6's device
 * command system, since it is simulation-specific rather than a simulated
 * device command) and an optional {@code deviceId} query filter on the
 * list endpoint for the frontend's per-device simulation history view.
 */
@RestController
@RequestMapping("/api/v1/simulations")
class SimulationController {

    private final TransactionalSimulationService service;

    SimulationController(TransactionalSimulationService service) {
        this.service = service;
    }

    @GetMapping
    public List<SimulationResponse> listSimulations(@RequestParam(name = "deviceId", required = false) String deviceId) {
        List<Simulation> simulations = deviceId == null
                ? service.listSimulations()
                : service.listSimulationsForDevice(DeviceId.fromString(deviceId));
        return simulations.stream().map(SimulationResponse::from).toList();
    }

    @DeleteMapping("/history")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearPastSimulations() {
        service.clearPast();
    }

    @PostMapping
    public ResponseEntity<SimulationResponse> createSimulation(@Valid @RequestBody CreateSimulationRequest request) {
        Simulation simulation = service.createSimulation(new CreateSimulationCommand(
                DeviceId.fromString(request.deviceId()), request.scenarioType(),
                Duration.ofMillis(request.intervalMillis()), request.randomSeed()));
        return ResponseEntity.status(HttpStatus.CREATED).body(SimulationResponse.from(simulation));
    }

    @GetMapping("/{id}")
    public SimulationResponse getSimulation(@PathVariable("id") String id) {
        return SimulationResponse.from(service.getSimulation(SimulationId.fromString(id)));
    }

    @PostMapping("/{id}/start")
    public SimulationResponse start(@PathVariable("id") String id) {
        return SimulationResponse.from(service.start(SimulationId.fromString(id)));
    }

    @PostMapping("/{id}/pause")
    public SimulationResponse pause(@PathVariable("id") String id) {
        return SimulationResponse.from(service.pause(SimulationId.fromString(id)));
    }

    @PostMapping("/{id}/resume")
    public SimulationResponse resume(@PathVariable("id") String id) {
        return SimulationResponse.from(service.resume(SimulationId.fromString(id)));
    }

    @PostMapping("/{id}/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stop(@PathVariable("id") String id) {
        service.stop(SimulationId.fromString(id));
    }

    @PostMapping("/{id}/scenario")
    public SimulationResponse changeScenario(@PathVariable("id") String id, @Valid @RequestBody ScenarioChangeRequest request) {
        return SimulationResponse.from(service.changeScenario(SimulationId.fromString(id), request.scenarioType()));
    }
}
