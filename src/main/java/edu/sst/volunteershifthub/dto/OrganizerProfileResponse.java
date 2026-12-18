package edu.sst.volunteershifthub.dto;

import java.util.List;

public record OrganizerProfileResponse(
        Long id,
        String organizationName,
        String contactEmail,
        String mission,
        List<String> causes) {
}
