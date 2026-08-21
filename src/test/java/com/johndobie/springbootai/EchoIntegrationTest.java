package com.johndobie.springbootai;

import static org.assertj.core.api.Assertions.assertThat;

import com.johndobie.springbootai.controller.EchoController;
import com.johndobie.springbootai.dto.EchoResponse;
import com.johndobie.springbootai.model.EchoMessage;
import com.johndobie.springbootai.repository.EchoMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
class EchoIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private EchoMessageRepository echoMessageRepository;

    @BeforeEach
    void setUp() {
        echoMessageRepository.deleteAll();
    }

    @Test
    void shouldPersistMessage_whenEchoCalled() {
        ResponseEntity<EchoResponse> response = restTemplate.getForEntity(
                EchoController.BASE_PATH + "?message=hello", EchoResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("hello");

        assertThat(echoMessageRepository.count()).isEqualTo(1);
        EchoMessage stored = echoMessageRepository.findAll().get(0);
        assertThat(stored.getMessage()).isEqualTo("hello");
        assertThat(stored.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldPersistEachMessage_whenEchoCalledMultipleTimes() {
        restTemplate.getForEntity(EchoController.BASE_PATH + "?message=first", EchoResponse.class);
        restTemplate.getForEntity(EchoController.BASE_PATH + "?message=second", EchoResponse.class);

        assertThat(echoMessageRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldNotPersistMessage_whenMessageBlank() {
        ResponseEntity<EchoResponse> response = restTemplate.getForEntity(
                EchoController.BASE_PATH + "?message= ", EchoResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(echoMessageRepository.count()).isEqualTo(0);
    }
}
