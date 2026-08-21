package com.johndobie.springbootai.dto;

import java.time.Instant;

public record EchoResponse(String message, Instant timestamp) {
}
