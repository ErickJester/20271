package com.ipn.mx.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FraseDTO(
        @NotBlank @Size(max = 500) String textoFrase,
        @NotBlank @Size(max = 150) String autorFrase) {
}
