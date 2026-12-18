package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrganizerProfileReplaceRequest(
        @NotBlank @Size(max = 120) String organizationName,
        @NotBlank @Email @Size(max = 254) String contactEmail,
        @NotBlank @Size(max = 1000) String mission,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> causes) {
}
