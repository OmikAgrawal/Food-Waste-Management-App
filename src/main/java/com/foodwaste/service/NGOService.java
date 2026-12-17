package com.foodwaste.service;

import com.foodwaste.dto.NGORequest;
import com.foodwaste.dto.NgoSummary;
import com.foodwaste.entity.NGO;
import com.foodwaste.exception.ConflictException;
import com.foodwaste.repository.NGORepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class NGOService {
    private final NGORepository ngoRepository;

    public NGOService(NGORepository ngoRepository) {
        this.ngoRepository = ngoRepository;
    }

    public NGO register(NGORequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (ngoRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An NGO with this email already exists");
        }
        NGO ngo = new NGO();
        ngo.setName(request.name().trim());
        ngo.setContactPerson(request.contactPerson().trim());
        ngo.setPhone(request.phone().trim());
        ngo.setEmail(normalizedEmail);
        ngo.setAddress(request.address().trim());
        return ngoRepository.save(ngo);
    }

    @Transactional(readOnly = true)
    public List<NgoSummary> findAllSummaries() {
        return ngoRepository.findAll().stream()
                .map(NgoSummary::from)
                .toList();
    }
}
