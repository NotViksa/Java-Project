
package com.tu.javaproject.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

public record GuestDto(

    @Schema(description = "Guest ID")
    Long id,

    @NotBlank
    @Size(max = 50)
    @Schema(description = "First name")
    String firstName,

    @NotBlank
    @Size(max = 50)
    @Schema(description = "Last name")
    String lastName,

    @NotBlank
    @Email
    @Size(max = 100)
    @Schema(description = "Email address")
    String email,

    @NotBlank
    @Size(max = 20)
    @Schema(description = "Phone number")
    String phoneNumber

) {
}
