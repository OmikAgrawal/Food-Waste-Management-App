package com.foodwaste.repository;

import com.foodwaste.entity.Donor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DonorRepository extends JpaRepository<Donor, Long> {
    Optional<Donor> findByUser_Id(Long userId);
    Optional<Donor> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
