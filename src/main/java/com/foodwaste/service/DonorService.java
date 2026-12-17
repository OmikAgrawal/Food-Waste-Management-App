package com.foodwaste.service;

import com.foodwaste.dto.DonorRequest;
import com.foodwaste.entity.Donor;
import com.foodwaste.exception.ConflictException;
import com.foodwaste.repository.DonorRepository;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DonorService {
    private final DonorRepository donorRepository;

    public DonorService(DonorRepository donorRepository) {
        this.donorRepository = donorRepository;
    }

    public Donor register(DonorRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (donorRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A donor with this email already exists");
        }
        Donor donor = new Donor();
        donor.setName(request.name().trim());
        donor.setOrganizationType(request.organizationType());
        donor.setPhone(request.phone().trim());
        donor.setEmail(normalizedEmail);
        donor.setAddress(request.address().trim());
        return donorRepository.save(donor);
    }
}
