package com.foodwaste.service;

import com.foodwaste.entity.*;
import com.foodwaste.repository.CollectionRequestRepository;
import com.foodwaste.repository.DonationRepository;
import com.foodwaste.repository.DonorRepository;
import com.foodwaste.repository.NGORepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DonationServiceTest {
    @Mock
    private DonationRepository donationRepository;
    @Mock
    private DonorRepository donorRepository;
    @Mock
    private NGORepository ngoRepository;
    @Mock
    private CollectionRequestRepository collectionRequestRepository;

    private DonationService donationService;

    @BeforeEach
    void setUp() {
        donationService = new DonationService(
                donationRepository, donorRepository, ngoRepository, collectionRequestRepository);
    }

    @Test
    void acceptingThenCollectingUpdatesDonationStatus() {
        Donation donation = donation(DonationStatus.REQUESTED);
        CollectionRequest request = request(donation);
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        when(collectionRequestRepository.findFirstByDonation_IdAndRequestStatusOrderByRequestedAtDesc(
                1L, RequestStatus.PENDING)).thenReturn(Optional.of(request));
        when(collectionRequestRepository.findFirstByDonation_IdAndRequestStatusOrderByRequestedAtDesc(
                1L, RequestStatus.ACCEPTED)).thenReturn(Optional.of(request));
        when(donationRepository.save(donation)).thenReturn(donation, donation);

        donationService.updateStatus(1L, "ACCEPTED");

        assertEquals(DonationStatus.ACCEPTED, donation.getStatus());
        assertEquals(RequestStatus.ACCEPTED, request.getRequestStatus());
        verify(collectionRequestRepository).save(request);

        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        donationService.updateStatus(1L, "COLLECTED");

        assertEquals(DonationStatus.COLLECTED, donation.getStatus());
        assertEquals(RequestStatus.COLLECTED, request.getRequestStatus());
    }

    @Test
    void rejectingRequestReturnsDonationToAvailable() {
        Donation donation = donation(DonationStatus.REQUESTED);
        CollectionRequest request = request(donation);
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        when(collectionRequestRepository.findFirstByDonation_IdAndRequestStatusOrderByRequestedAtDesc(
                1L, RequestStatus.PENDING)).thenReturn(Optional.of(request));
        when(donationRepository.save(donation)).thenReturn(donation);

        donationService.updateStatus(1L, "REJECTED");

        assertEquals(DonationStatus.AVAILABLE, donation.getStatus());
        assertEquals(RequestStatus.REJECTED, request.getRequestStatus());
        verify(collectionRequestRepository).save(request);
    }

    @Test
    void donorCannotUpdateAnotherDonorsDonation() {
        Donation donation = donation(DonationStatus.REQUESTED);
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));

        assertThrows(com.foodwaste.exception.ForbiddenException.class,
                () -> donationService.updateStatus(1L, "ACCEPTED", 2L));
    }

    @Test
    void globalStatisticsIncludeActiveNgosAndDonors() {
        when(donationRepository.count()).thenReturn(3L);
        when(donationRepository.sumAllQuantities()).thenReturn(24.5);
        when(donationRepository.countByStatus(DonationStatus.COLLECTED)).thenReturn(1L);
        when(donationRepository.sumQuantitiesByStatus(DonationStatus.COLLECTED)).thenReturn(4.0);
        when(ngoRepository.count()).thenReturn(2L);
        when(donorRepository.count()).thenReturn(2L);

        var stats = donationService.getStatistics();

        assertEquals(3L, stats.totalDonationsCount());
        assertEquals(24.5, stats.totalQuantityKg());
        assertEquals(1L, stats.collectedDonationsCount());
        assertEquals(4.0, stats.collectedQuantityKg());
        assertEquals(2L, stats.totalActiveNgos());
        assertEquals(2L, stats.totalDonors());
    }

    @Test
    void findAvailableDonationsSupportsIncludeRequestedFlag() {
        Donation available = donation(DonationStatus.AVAILABLE);
        when(donationRepository.findByStatusInAndExpiryTimeAfterOrderByCreatedAtDesc(
                eq(List.of(DonationStatus.AVAILABLE)), any(LocalDateTime.class)))
                .thenReturn(List.of(available));
        when(donationRepository.findByStatusInAndExpiryTimeAfterOrderByCreatedAtDesc(
                eq(List.of(DonationStatus.AVAILABLE, DonationStatus.REQUESTED)), any(LocalDateTime.class)))
                .thenReturn(List.of(available, donation(DonationStatus.REQUESTED)));

        assertEquals(1, donationService.findAvailableDonations(false).size());
        assertEquals(2, donationService.findAvailableDonations(true).size());
    }

    @Test
    void requestCollectionRejectsDuplicatePendingRequest() {
        Donation donation = donation(DonationStatus.AVAILABLE);
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(collectionRequestRepository.existsByDonation_IdAndRequestStatus(1L, RequestStatus.PENDING))
                .thenReturn(true);

        assertThrows(com.foodwaste.exception.ConflictException.class,
                () -> donationService.requestCollection(1L, 10L));
    }

    @Test
    void requestCollectionRejectsExpiredDonation() {
        Donation donation = donation(DonationStatus.AVAILABLE);
        donation.setExpiryTime(LocalDateTime.now().minusMinutes(5));
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(collectionRequestRepository.existsByDonation_IdAndRequestStatus(1L, RequestStatus.PENDING))
                .thenReturn(false);

        assertThrows(com.foodwaste.exception.ConflictException.class,
                () -> donationService.requestCollection(1L, 10L));
    }

    @Test
    void acceptingExpiredDonationIsRejected() {
        Donation donation = donation(DonationStatus.REQUESTED);
        donation.setExpiryTime(LocalDateTime.now().minusMinutes(5));
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));

        assertThrows(com.foodwaste.exception.ConflictException.class,
                () -> donationService.updateStatus(1L, "ACCEPTED"));
    }

    private Donation donation(DonationStatus status) {
        Donation donation = new Donation();
        donation.setId(1L);
        Donor donor = new Donor();
        donor.setId(1L);
        donor.setName("Test donor");
        donation.setDonor(donor);
        donation.setStatus(status);
        donation.setExpiryTime(LocalDateTime.now().plusDays(1));
        return donation;
    }

    private CollectionRequest request(Donation donation) {
        CollectionRequest request = new CollectionRequest();
        request.setDonation(donation);
        request.setRequestStatus(RequestStatus.PENDING);
        return request;
    }
}
