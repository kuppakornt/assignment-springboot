package com.example.assignment.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank(message = "Name must not be blank")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        @Pattern(
                regexp = "^[\\p{L}\\p{M}.'\\-\\s]+$",
                message = "Name must contain only letters (Thai or English), spaces, dots (.), hyphens (-), or apostrophes (')"
        )
        String name,

        @NotBlank(message = "Username must not be blank")
        @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
        @Pattern(
                regexp = "^[a-zA-Z0-9._-]+$",
                message = "Username must contain only alphanumeric characters, dots (.), underscores (_), or hyphens (-) without spaces"
        )
        String username,

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        @Size(max = 100, message = "Email must not exceed 100 characters")
        String email,

        @Size(max = 30, message = "Phone number must not exceed 30 characters")
        @Pattern(
                regexp = "^$|^[0-9()+.\\-\\s]+(?:\\s*(?:x|ext\\.?)\\s*[0-9]+)?$",
                message = "Phone number format is invalid (e.g., 1-770-736-8031 x56442, (254)954-1289, or 024-648-3804)"
        )
        String phone,

        @Size(max = 100, message = "Website must not exceed 100 characters")
        @Pattern(
                regexp = "^$|^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$",
                message = "Website must be a valid domain or URL (e.g., hildegard.org or https://example.com)"
        )
        String website
) {
}
