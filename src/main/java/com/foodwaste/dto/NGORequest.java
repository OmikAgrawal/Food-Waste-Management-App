package com.foodwaste.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NGORequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 150) String contactPerson,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 500) String address
) {
}
