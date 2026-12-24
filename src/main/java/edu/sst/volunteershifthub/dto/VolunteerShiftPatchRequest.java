package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record VolunteerShiftPatchRequest(
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String title,
    @Pattern(regexp = "(?s).*\\S.*") String description,
    @Size(min = 1) Set<@NotBlank @Size(max = 255) String> causes,
    @Positive Long ownerId
) {}
