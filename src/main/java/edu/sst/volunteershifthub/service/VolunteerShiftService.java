package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.ResourceNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import edu.sst.volunteershifthub.util.TagUtils;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepository;
    private final OrganizerProfileRepository profileRepository;

    public VolunteerShiftService(VolunteerShiftRepository shiftRepository,
                                 OrganizerProfileRepository profileRepository) {
        this.shiftRepository = shiftRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift();
        shift.setTitle(request.title().trim());
        shift.setDescription(request.description().trim());
        shift.setTags(TagUtils.normalize(request.tags()));
        shift.setOwner(getOwnerOrThrow(request.ownerId()));
        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> findAll() {
        return shiftRepository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    /** PUT: the request carries the full editable state (including the owner); the id is preserved. */
    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getOrThrow(id);
        OrganizerProfile owner = getOwnerOrThrow(request.ownerId());

        shift.setTitle(request.title().trim());
        shift.setDescription(request.description().trim());
        shift.setTags(TagUtils.normalize(request.tags()));
        shift.setOwner(owner);
        return toResponse(shiftRepository.save(shift));
    }

    /** PATCH: only non-null fields are applied. Absent and explicit null both mean "unchanged". */
    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getOrThrow(id);

        if (request.title() != null) {
            shift.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            shift.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            shift.setTags(TagUtils.normalize(request.tags()));
        }
        if (request.ownerId() != null) {
            shift.setOwner(getOwnerOrThrow(request.ownerId()));
        }
        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> searchByTag(String tag) {
        String searchTag = TagUtils.requireSearchTag(tag);
        return shiftRepository.findDistinctByTag(searchTag).stream().map(this::toResponse).toList();
    }

    /** Checks that the owner exists first (404 if not), then returns its listings. */
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException("Organizer profile not found: " + ownerId);
        }
        return shiftRepository.findByOwner_Id(ownerId).stream()
                .sorted(Comparator.comparing(VolunteerShift::getId))
                .map(this::toResponse)
                .toList();
    }

    // ---------------------------------------------------------------- helpers

    private VolunteerShift getOrThrow(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer shift not found: " + id));
    }

    private OrganizerProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer profile not found: " + ownerId));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                List.copyOf(shift.getTags()),
                shift.getOwner().getId());
    }
}
