package org.tubespbo.dto;

public record LoginResponse(
    String role,
    String id,
    String name
) {}
