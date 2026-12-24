package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.*;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class VolunteerShiftService {

    private final VolunteerShiftRepository repository;
    private final OrganizerProfileRepository profiles;

    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift();
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title());
        shift.setDescription(request.description());
        shift.setCauses(new HashSet<>(request.causes()));

        return toResponse(repository.save(shift));
    }

    public List<VolunteerShiftResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getShift(id));
    }

    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getShift(id);
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title());
        shift.setDescription(request.description());
        shift.setCauses(new HashSet<>(request.causes()));

        return toResponse(repository.save(shift));
    }

    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getShift(id);

        if (request.ownerId() != null) {
            shift.setOwner(getOwner(request.ownerId()));
        }
        if (request.title() != null) {
            shift.setTitle(request.title());
        }
        if (request.description() != null) {
            shift.setDescription(request.description());
        }
        if (request.causes() != null) {
            shift.setCauses(new HashSet<>(request.causes()));
        }

        return toResponse(repository.save(shift));
    }

    public List<VolunteerShiftResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(tag).stream().map(this::toResponse).toList();
    }

    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return repository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private VolunteerShift getShift(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Shift not found"));
    }

    private OrganizerProfile getOwner(Long ownerId) {
        return profiles.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer not found"));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                Set.copyOf(shift.getCauses()),
                shift.getOwner().getId()
        );
    }
}
