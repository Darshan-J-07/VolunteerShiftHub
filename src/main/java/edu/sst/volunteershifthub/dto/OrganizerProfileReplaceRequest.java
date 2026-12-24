package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record OrganizerProfileReplaceRequest(
    @NotBlank @Size(max = 255) String organizationName,
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Size(max = 255) String mission,
    @NotEmpty Set<@NotBlank @Size(max = 255) String> causes
) {}
