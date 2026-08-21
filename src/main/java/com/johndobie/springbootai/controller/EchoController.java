package com.johndobie.springbootai.controller;

import com.johndobie.springbootai.dto.EchoResponse;
import com.johndobie.springbootai.service.EchoService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping(EchoController.BASE_PATH)
@RequiredArgsConstructor
@Validated
public class EchoController {

    public static final String BASE_PATH = "/v1/echo";

    private final EchoService echoService;

    @GetMapping
    public ResponseEntity<EchoResponse> echo(
            @RequestParam @NotBlank(message = "message must not be blank") String message) {
        log.info("Received echo request");
        return ResponseEntity.ok(echoService.echo(message));
    }
}
