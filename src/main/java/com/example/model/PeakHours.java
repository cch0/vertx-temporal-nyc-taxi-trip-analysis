package com.example.model;

import java.util.List;

public record PeakHours(List<HourEntry> entries) {

    public record HourEntry(int hour, int dayOfWeek, long trips) {
    }
}
