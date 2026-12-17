package com.foodwaste.dto;

import com.foodwaste.entity.FoodType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record DonationRequest(
        @NotBlank @Size(max = 180) String foodName,
        @NotNull FoodType foodType,
        @NotNull @Positive Double quantityKg,
        @NotBlank @Size(max = 500) String pickupLocation,
        @NotNull @Future LocalDateTime expiryTime
) {
}
