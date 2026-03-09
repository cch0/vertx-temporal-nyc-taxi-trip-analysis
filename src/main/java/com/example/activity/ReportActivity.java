package com.example.activity;

import com.example.model.MonthlyVolumes;
import com.example.model.PeakHours;
import com.example.model.ReportRequest;
import com.example.model.ZoneFareStats;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface ReportActivity {

    @ActivityMethod
    MonthlyVolumes computeMonthlyVolumes(ReportRequest request);

    @ActivityMethod
    ZoneFareStats computeZoneFareStats(ReportRequest request);

    @ActivityMethod
    PeakHours computePeakHours(ReportRequest request);
}
