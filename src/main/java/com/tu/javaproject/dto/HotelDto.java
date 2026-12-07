
package com.tu.javaproject.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record HotelDto(

    @Schema(description = "Hotel ID")
    Long id,

    @NotBlank
    @Size(max = 100)
    @Schema(description = "Hotel name")
    String name,

    @NotBlank
    @Size(max = 100)
    @Schema(description = "City")
    String city,

    @NotBlank
    @Size(max = 200)
    @Schema(description = "Hotel address")
    String address,

    @Size(max = 1000)
    @Schema(description = "Hotel description")
    String description

) {
}
