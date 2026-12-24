package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record VolunteerShiftReplaceRequest(
    @NotBlank @Size(max = 255) String title,
    @NotBlank String description,
    @NotEmpty Set<@NotBlank @Size(max = 255) String> causes,
    @NotNull @Positive Long ownerId
) {}
