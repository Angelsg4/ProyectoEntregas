package com.proyecto.entregas.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CrearRepartidorDTO(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank String telefono,
        @NotBlank String vehiculo,
        @NotBlank @Email @Size(max = 255) String correo,
        @NotBlank @Size(min = 8) String contrasena
) {
}