package com.jaiganesh.interviewSathi.dtos;

import jakarta.validation.constraints.NotBlank;

public record CreateOrderRequest(@NotBlank String packId) {

}
