package com.example.model;

public record AnalyticalReport(
        MonthlyVolumes monthlyVolumes,
        ZoneFareStats zoneFareStats,
        PeakHours peakHours) {
}
