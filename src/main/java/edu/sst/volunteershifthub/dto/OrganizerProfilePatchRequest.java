package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record OrganizerProfilePatchRequest(
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String organizationName,
    @Email @Size(max = 255) @Pattern(regexp = "(?s).*\\S.*") String email,
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String mission,
    @Size(min = 1) Set<@NotBlank @Size(max = 255) String> causes
) {}
