package com.foodwaste.controller;

import com.foodwaste.dto.NGORequest;
import com.foodwaste.dto.NgoSummary;
import com.foodwaste.entity.NGO;
import com.foodwaste.service.NGOService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ngos")
public class NGOController {
    private final NGOService ngoService;

    public NGOController(NGOService ngoService) {
        this.ngoService = ngoService;
    }

    @GetMapping
    public List<NgoSummary> listPartnerNgos() {
        return ngoService.findAllSummaries();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NGO register(@Valid @RequestBody NGORequest request) {
        return ngoService.register(request);
    }
}
