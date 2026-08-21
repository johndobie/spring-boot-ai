package com.johndobie.springbootai.service;

import com.johndobie.springbootai.dto.EchoResponse;
import com.johndobie.springbootai.model.EchoMessage;
import com.johndobie.springbootai.repository.EchoMessageRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EchoService {

    private final EchoMessageRepository echoMessageRepository;
    private final MeterRegistry meterRegistry;

    public EchoResponse echo(String message) {
        log.debug("Echoing message of length {}", message.length());
        meterRegistry.counter("echo.messages").increment();

        EchoMessage saved = echoMessageRepository.save(new EchoMessage(message, Instant.now()));
        return new EchoResponse(saved.getMessage(), saved.getCreatedAt());
    }
}
