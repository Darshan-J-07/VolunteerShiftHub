package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.*;
import edu.sst.volunteershifthub.service.VolunteerShiftService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class VolunteerShiftController {

    private final VolunteerShiftService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VolunteerShiftResponse create(
            @Valid @RequestBody VolunteerShiftCreateRequest request) {

        return service.create(request);
    }

    @GetMapping
    public List<VolunteerShiftResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public VolunteerShiftResponse findById(
            @PathVariable @Positive Long id) {

        return service.findById(id);
    }

    @PutMapping("/{id}")
    public VolunteerShiftResponse replace(
            @PathVariable @Positive Long id,
            @Valid @RequestBody VolunteerShiftReplaceRequest request) {

        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public VolunteerShiftResponse patch(
            @PathVariable @Positive Long id,
            @Valid @RequestBody VolunteerShiftPatchRequest request) {

        return service.patch(id, request);
    }

    @GetMapping("/search")
    public List<VolunteerShiftResponse> searchByTag(
            @RequestParam @NotBlank String tag) {

        return service.searchByTag(tag);
    }

    @GetMapping("/by-owner/{ownerId}")
    public List<VolunteerShiftResponse> findByOwnerId(
            @PathVariable @Positive Long ownerId) {

        return service.findByOwnerId(ownerId);
    }
}
