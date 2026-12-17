package com.foodwaste.repository;

import com.foodwaste.entity.NGO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NGORepository extends JpaRepository<NGO, Long> {
    Optional<NGO> findByUser_Id(Long userId);
    Optional<NGO> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
