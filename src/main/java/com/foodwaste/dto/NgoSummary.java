package com.foodwaste.dto;

import com.foodwaste.entity.NGO;

public record NgoSummary(
        Long id,
        String name,
        String contactPerson,
        String address
) {
    public static NgoSummary from(NGO ngo) {
        return new NgoSummary(ngo.getId(), ngo.getName(), ngo.getContactPerson(), ngo.getAddress());
    }
}
