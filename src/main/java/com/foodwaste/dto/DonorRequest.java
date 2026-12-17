package com.foodwaste.dto;

import com.foodwaste.entity.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DonorRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull OrganizationType organizationType,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 500) String address
) {
}
