package com.bully.process.controller;

import com.bully.process.dto.ElectionMessage;
import com.bully.process.model.ProcessState;
import com.bully.process.service.BullyProcessService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para la comunicacion entre procesos del cluster Bully.
 * Expone los endpoints que otros procesos invocan durante la eleccion,
 * ademas de endpoints de administracion y monitoreo.
 */
@RestController
@RequestMapping("/api/process")
public class ProcessController {

    private final BullyProcessService processService;

    public ProcessController(BullyProcessService processService) {
        this.processService = processService;
    }

    @PostMapping("/receive-election")
    public ResponseEntity<Void> receiveElection(@RequestBody ElectionMessage message) {
        processService.receiveElection(message.getSenderId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/receive-ok")
    public ResponseEntity<Void> receiveOk(@RequestBody ElectionMessage message) {
        processService.receiveOk(message.getSenderId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/receive-coordinator")
    public ResponseEntity<Void> receiveCoordinator(@RequestBody ElectionMessage message) {
        processService.receiveCoordinator(message.getSenderId());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/state")
    public ResponseEntity<ProcessState> getState() {
        return ResponseEntity.ok(processService.getState());
    }

    @PostMapping("/deactivate")
    public ResponseEntity<Void> deactivate() {
        processService.setActivo(false);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/activate")
    public ResponseEntity<Void> activate() {
        processService.setActivo(true);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/start-election")
    public ResponseEntity<Void> startElection() {
        processService.startElection();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/health")
    public ResponseEntity<Void> health() {
        return ResponseEntity.ok().build();
    }

    @PostMapping("/toggle-byzantine")
    public ResponseEntity<Void> toggleByzantine() {
        processService.setBizantino(!processService.isBizantino());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/vote")
    public ResponseEntity<java.util.Map<String, String>> getVote(@RequestParam("fromId") int fromId) {
        String vote = processService.getVoteFor(fromId);
        return ResponseEntity.ok(java.util.Map.of("vote", vote));
    }

    @PostMapping("/start-consensus")
    public ResponseEntity<Void> startConsensus(@RequestBody java.util.Map<String, String> request) {
        String votoHonesto = request.getOrDefault("votoHonesto", "SI");
        processService.ejecutarRondaConsenso(votoHonesto);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/consensus-results")
    public ResponseEntity<java.util.Map<String, Object>> getConsensusResults() {
        return ResponseEntity.ok(processService.getConsensusResults());
    }
}
