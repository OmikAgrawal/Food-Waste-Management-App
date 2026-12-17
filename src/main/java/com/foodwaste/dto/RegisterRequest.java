package com.foodwaste.dto;

import com.foodwaste.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 255) String password,
        @NotNull Role role,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank @Size(max = 500) String address
) {
}
