package com.foodwaste.service;

import com.foodwaste.dto.NGORequest;
import com.foodwaste.dto.NgoSummary;
import com.foodwaste.entity.NGO;
import com.foodwaste.repository.NGORepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NGOService {
    private final NGORepository ngoRepository;

    public NGOService(NGORepository ngoRepository) {
        this.ngoRepository = ngoRepository;
    }

    public NGO register(NGORequest request) {
        NGO ngo = new NGO();
        ngo.setName(request.name());
        ngo.setContactPerson(request.contactPerson());
        ngo.setPhone(request.phone());
        ngo.setEmail(request.email());
        ngo.setAddress(request.address());
        return ngoRepository.save(ngo);
    }

    @Transactional(readOnly = true)
    public List<NgoSummary> findAllSummaries() {
        return ngoRepository.findAll().stream()
                .map(NgoSummary::from)
                .toList();
    }
}
