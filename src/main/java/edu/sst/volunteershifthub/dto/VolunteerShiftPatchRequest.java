package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Every field is optional. null (absent or explicit null) = "leave unchanged". */
public record VolunteerShiftPatchRequest(
        @Pattern(regexp = ValidationPatterns.NON_BLANK) @Size(max = 150) String title,
        @Pattern(regexp = ValidationPatterns.NON_BLANK) @Size(max = 2000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
        @Positive Long ownerId) {
}
