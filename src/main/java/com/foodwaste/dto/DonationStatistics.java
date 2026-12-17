package com.foodwaste.dto;

public record DonationStatistics(
        long totalDonationsCount,
        double totalQuantityKg,
        long collectedDonationsCount,
        double collectedQuantityKg,
        long totalActiveNgos,
        long totalDonors
) {
    public DonationStatistics(
            long totalDonationsCount,
            double totalQuantityKg,
            long collectedDonationsCount,
            double collectedQuantityKg) {
        this(totalDonationsCount, totalQuantityKg, collectedDonationsCount, collectedQuantityKg, 0L, 0L);
    }
}
