package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.DuplicateEmailException;
import edu.sst.volunteershifthub.exception.ResourceNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.util.TagUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileService(OrganizerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String email = normalizeEmail(request.contactEmail());
        ensureEmailAvailable(email, null);

        OrganizerProfile profile = new OrganizerProfile();
        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission().trim());
        profile.setCauses(TagUtils.normalize(request.causes()));
        return toResponse(saveAndFlush(profile));
    }

    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    /** PUT: the request carries the full editable state; the generated id is preserved. */
    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getOrThrow(id);
        String email = normalizeEmail(request.contactEmail());
        ensureEmailAvailable(email, id);

        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission().trim());
        profile.setCauses(TagUtils.normalize(request.causes()));
        return toResponse(saveAndFlush(profile));
    }

    /** PATCH: only non-null fields are applied. Absent and explicit null both mean "unchanged". */
    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getOrThrow(id);

        if (request.organizationName() != null) {
            profile.setOrganizationName(request.organizationName().trim());
        }
        if (request.contactEmail() != null) {
            String email = normalizeEmail(request.contactEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.mission() != null) {
            profile.setMission(request.mission().trim());
        }
        if (request.causes() != null) {
            profile.setCauses(TagUtils.normalize(request.causes()));
        }
        return toResponse(saveAndFlush(profile));
    }

    public List<OrganizerProfileResponse> searchByTag(String tag) {
        String searchTag = TagUtils.requireSearchTag(tag);
        return repository.findDistinctByTag(searchTag).stream().map(this::toResponse).toList();
    }

    // ---------------------------------------------------------------- helpers

    private OrganizerProfile getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer profile not found: " + id));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateEmailException(email);
                });
    }

    /** Flushes so a unique-constraint race is reported as 409 instead of a 500 at commit time. */
    private OrganizerProfile saveAndFlush(OrganizerProfile profile) {
        try {
            return repository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateEmailException(profile.getEmail());
        }
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getEmail(),
                profile.getMission(),
                List.copyOf(profile.getCauses()));
    }
}
