package com.foodwaste.repository;

import com.foodwaste.entity.CollectionRequest;
import com.foodwaste.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface CollectionRequestRepository extends JpaRepository<CollectionRequest, Long> {
    boolean existsByDonation_IdAndRequestStatus(Long donationId, RequestStatus requestStatus);
    Optional<CollectionRequest> findFirstByDonation_IdAndRequestStatusOrderByRequestedAtDesc(
            Long donationId, RequestStatus requestStatus);
    List<CollectionRequest> findByDonation_Donor_IdOrderByRequestedAtDesc(Long donorId);
    List<CollectionRequest> findByNgo_IdOrderByRequestedAtDesc(Long ngoId);
}
