package com.example.model;

import java.util.List;

public record MonthlyVolumes(List<MonthEntry> entries) {

    public record MonthEntry(int month, long trips, double revenue) {
    }
}
