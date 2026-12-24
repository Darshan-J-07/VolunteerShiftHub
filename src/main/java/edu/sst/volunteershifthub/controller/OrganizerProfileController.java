package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.*;
import edu.sst.volunteershifthub.service.OrganizerProfileService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class OrganizerProfileController {

    private final OrganizerProfileService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganizerProfileResponse create(
            @Valid @RequestBody OrganizerProfileCreateRequest request) {

        return service.create(request);
    }

    @GetMapping
    public List<OrganizerProfileResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public OrganizerProfileResponse findById(
            @PathVariable @Positive Long id) {

        return service.findById(id);
    }

    @PutMapping("/{id}")
    public OrganizerProfileResponse replace(
            @PathVariable @Positive Long id,
            @Valid @RequestBody OrganizerProfileReplaceRequest request) {

        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public OrganizerProfileResponse patch(
            @PathVariable @Positive Long id,
            @Valid @RequestBody OrganizerProfilePatchRequest request) {

        return service.patch(id, request);
    }

    @GetMapping("/search")
    public List<OrganizerProfileResponse> searchByTag(
            @RequestParam @NotBlank String tag) {

        return service.searchByTag(tag);
    }
}
