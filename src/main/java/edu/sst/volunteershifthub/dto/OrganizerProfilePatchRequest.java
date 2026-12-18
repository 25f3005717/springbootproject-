package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Every field is optional. null (absent or explicit null) = "leave unchanged". */
public record OrganizerProfilePatchRequest(
        @Pattern(regexp = ValidationPatterns.NON_BLANK) @Size(max = 120) String organizationName,
        @Pattern(regexp = ValidationPatterns.NON_BLANK) @Email @Size(max = 254) String contactEmail,
        @Pattern(regexp = ValidationPatterns.NON_BLANK) @Size(max = 1000) String mission,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> causes) {
}
