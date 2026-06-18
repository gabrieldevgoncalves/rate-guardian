package com.rateguardian.web;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.rateguardian.circuitbreaker.CircuitStateChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public class SseEmitterRegistry {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final DashboardSnapshotService snapshots;

    public SseEmitterRegistry(DashboardSnapshotService snapshots) {
        this.snapshots = snapshots;
    }

    public SseEmitter create() {
        SseEmitter emitter = new SseEmitter(60_000L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));
        sendTo(emitter, snapshots.current());
        return emitter;
    }

    @EventListener
    public void onStateChange(CircuitStateChangedEvent event) {
        broadcast();
    }

    @Scheduled(fixedDelayString = "${rate-guardian.dashboard.snapshot-interval-ms:1000}")
    public void pushSnapshot() {
        if (!emitters.isEmpty()) {
            broadcast();
        }
    }

    private void broadcast() {
        DashboardPayload payload = snapshots.current();
        for (SseEmitter emitter : emitters) {
            sendTo(emitter, payload);
        }
    }

    private void sendTo(SseEmitter emitter, DashboardPayload payload) {
        try {
            emitter.send(SseEmitter.event().name("snapshot").data(payload, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException ex) {
            emitters.remove(emitter);
        }
    }
}
