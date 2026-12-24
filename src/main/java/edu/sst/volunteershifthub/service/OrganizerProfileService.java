package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.*;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileResponse create(
            OrganizerProfileCreateRequest request) {

        checkEmail(request.email(), null);

        OrganizerProfile profile = new OrganizerProfile();

        profile.setOrganizationName(request.organizationName());
        profile.setEmail(normalizeEmail(request.email()));
        profile.setMission(request.mission());
        profile.setCauses(new HashSet<>(request.causes()));

        return save(profile);
    }

    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    public OrganizerProfileResponse replace(
            Long id, OrganizerProfileReplaceRequest request) {

        OrganizerProfile profile = getProfile(id);

        checkEmail(request.email(), id);

        profile.setOrganizationName(request.organizationName());
        profile.setEmail(normalizeEmail(request.email()));
        profile.setMission(request.mission());
        profile.setCauses(new HashSet<>(request.causes()));

        return save(profile);
    }

    public OrganizerProfileResponse patch(
            Long id, OrganizerProfilePatchRequest request) {

        OrganizerProfile profile = getProfile(id);

        if (request.email() != null) {
            checkEmail(request.email(), id);
            profile.setEmail(normalizeEmail(request.email()));
        }

        if (request.organizationName() != null) {
            profile.setOrganizationName(request.organizationName());
        }

        if (request.mission() != null) {
            profile.setMission(request.mission());
        }

        if (request.causes() != null) {
            profile.setCauses(new HashSet<>(request.causes()));
        }

        return save(profile);
    }

    public List<OrganizerProfileResponse> searchByTag(String tag) {

        if (tag.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Tag cannot be blank");
        }

        return repository.findDistinctByTag(tag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getProfile(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer not found"));
    }

    private void checkEmail(String email, Long id) {

        repository.findByEmailIgnoreCase(normalizeEmail(email))
                .ifPresent(profile -> {
                    if (!profile.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Email already exists");
                    }
                });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private OrganizerProfileResponse save(OrganizerProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Database constraint conflict", ex);
        }
    }

    private OrganizerProfileResponse toResponse(
            OrganizerProfile profile) {

        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getEmail(),
                profile.getMission(),
                Set.copyOf(profile.getCauses())
        );
    }
}
