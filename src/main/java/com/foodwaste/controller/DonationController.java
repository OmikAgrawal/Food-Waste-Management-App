package com.foodwaste.controller;

import com.foodwaste.dto.*;
import com.foodwaste.entity.Role;
import com.foodwaste.service.AuthService;
import com.foodwaste.service.DonationService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/donations")
public class DonationController {
    private final DonationService donationService;
    private final AuthService authService;

    public DonationController(DonationService donationService, AuthService authService) {
        this.donationService = donationService;
        this.authService = authService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonationResponse postDonation(
            @Valid @RequestBody DonationRequest request, HttpSession session) {
        var user = authService.requireRole(session, Role.DONOR);
        return donationService.postDonation(request, authService.requireDonorId(user));
    }

    @GetMapping("/available")
    public List<DonationResponse> getAvailableDonations(
            @RequestParam(defaultValue = "false") boolean includeRequested) {
        return donationService.findAvailableDonations(includeRequested);
    }

    @PostMapping("/{id}/request")
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionRequestResponse requestCollection(@PathVariable Long id, HttpSession session) {
        var user = authService.requireRole(session, Role.NGO);
        return donationService.requestCollection(id, authService.requireNgoId(user));
    }

    @PutMapping("/{id}/status")
    public DonationResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request, HttpSession session) {
        var user = authService.requireRole(session, Role.DONOR);
        return donationService.updateStatus(id, request.status(), authService.requireDonorId(user));
    }

    @GetMapping("/statistics")
    public DonationStatistics getStatistics(
            HttpSession session,
            @RequestParam(required = false) String scope) {
        if ("global".equalsIgnoreCase(scope) || session.getAttribute(AuthService.USER_ID) == null) {
            return donationService.getStatistics();
        }
        var user = authService.requireSignedIn(session);
        if (user.getRole() == Role.DONOR) {
            return donationService.getDonorStatistics(authService.requireDonorId(user));
        }
        return donationService.getNgoStatistics(authService.requireNgoId(user));
    }

    @GetMapping("/mine")
    public List<DonationResponse> getMyDonations(HttpSession session) {
        var user = authService.requireRole(session, Role.DONOR);
        return donationService.findDonorDonations(authService.requireDonorId(user));
    }

    @GetMapping("/requests/incoming")
    public List<CollectionRequestResponse> getIncomingRequests(HttpSession session) {
        var user = authService.requireRole(session, Role.DONOR);
        return donationService.findIncomingRequests(authService.requireDonorId(user));
    }

    @GetMapping("/requests/mine")
    public List<CollectionRequestResponse> getMyRequests(HttpSession session) {
        var user = authService.requireRole(session, Role.NGO);
        return donationService.findNgoRequests(authService.requireNgoId(user));
    }
}
