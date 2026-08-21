package com.johndobie.springbootai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.johndobie.springbootai.dto.EchoResponse;
import com.johndobie.springbootai.model.EchoMessage;
import com.johndobie.springbootai.repository.EchoMessageRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EchoServiceTest {

    @Mock
    private EchoMessageRepository echoMessageRepository;

    private final MeterRegistry meterRegistry = new SimpleMeterRegistry();

    private EchoService echoService;

    @Test
    void shouldReturnSameMessage_whenEchoCalled() {
        echoService = new EchoService(echoMessageRepository, meterRegistry);
        Instant now = Instant.now();
        when(echoMessageRepository.save(any(EchoMessage.class))).thenReturn(new EchoMessage("hello world", now));

        EchoResponse response = echoService.echo("hello world");

        assertThat(response.message()).isEqualTo("hello world");
        assertThat(response.timestamp()).isEqualTo(now);
    }

    @Test
    void shouldPersistMessage_whenEchoCalled() {
        echoService = new EchoService(echoMessageRepository, meterRegistry);
        when(echoMessageRepository.save(any(EchoMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        echoService.echo("hello world");

        verify(echoMessageRepository).save(any(EchoMessage.class));
    }

    @Test
    void shouldIncrementEchoCounter_whenEchoCalled() {
        echoService = new EchoService(echoMessageRepository, meterRegistry);
        when(echoMessageRepository.save(any(EchoMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        echoService.echo("hello world");

        assertThat(meterRegistry.counter("echo.messages").count()).isEqualTo(1.0);
    }
}
