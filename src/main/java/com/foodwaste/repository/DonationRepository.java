package com.foodwaste.repository;

import com.foodwaste.entity.Donation;
import com.foodwaste.entity.DonationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DonationRepository extends JpaRepository<Donation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Donation d WHERE d.id = :id")
    Optional<Donation> findByIdForUpdate(@Param("id") Long id);

    List<Donation> findByStatusAndExpiryTimeAfterOrderByCreatedAtDesc(
            DonationStatus status, LocalDateTime currentTime);

    List<Donation> findByStatusInAndExpiryTimeAfterOrderByCreatedAtDesc(
            List<DonationStatus> statuses, LocalDateTime currentTime);

    long countByStatus(DonationStatus status);
    List<Donation> findByDonor_IdOrderByCreatedAtDesc(Long donorId);
    long countByDonor_Id(Long donorId);
    long countByDonor_IdAndStatus(Long donorId, DonationStatus status);

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0.0) FROM Donation d")
    Double sumAllQuantities();

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0.0) FROM Donation d WHERE d.donor.id = :donorId")
    Double sumQuantitiesByDonor(Long donorId);

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0.0) FROM Donation d WHERE d.donor.id = :donorId AND d.status = :status")
    Double sumQuantitiesByDonorAndStatus(Long donorId, DonationStatus status);

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0.0) FROM Donation d WHERE d.status = :status")
    Double sumQuantitiesByStatus(DonationStatus status);
}
