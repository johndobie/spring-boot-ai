package com.johndobie.springbootai.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.johndobie.springbootai.dto.EchoResponse;
import com.johndobie.springbootai.service.EchoService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EchoController.class)
class EchoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EchoService echoService;

    @Test
    void shouldReturnEcho_whenMessageProvided() throws Exception {
        Instant now = Instant.now();
        when(echoService.echo(eq("hello"))).thenReturn(new EchoResponse("hello", now));

        mockMvc.perform(get(EchoController.BASE_PATH).param("message", "hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("hello"));
    }

    @Test
    void shouldReturnBadRequest_whenMessageBlank() throws Exception {
        mockMvc.perform(get(EchoController.BASE_PATH).param("message", " "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequest_whenMessageMissing() throws Exception {
        mockMvc.perform(get(EchoController.BASE_PATH))
                .andExpect(status().isBadRequest());
    }
}
