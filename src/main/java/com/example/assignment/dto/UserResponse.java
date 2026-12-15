package com.example.assignment.dto;

public record UserResponse(
        Long id,
        String name,
        String username,
        String email,
        String phone,
        String website
) {
}
