package com.rateguardian.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("${rate-guardian.dashboard.base-path:/rate-guardian/api}")
public class StreamController {

    private final SseEmitterRegistry emitters;

    public StreamController(SseEmitterRegistry emitters) {
        this.emitters = emitters;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return emitters.create();
    }
}
