package com.example.model;

import java.util.List;

public record ZoneFareStats(List<ZoneEntry> entries) {

    public record ZoneEntry(int locationId, long trips, double avgFare, double avgDistance) {
    }
}
