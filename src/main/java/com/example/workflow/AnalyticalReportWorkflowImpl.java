package com.example.workflow;

import com.example.activity.ReportActivity;
import com.example.model.AnalyticalReport;
import com.example.model.MonthlyVolumes;
import com.example.model.PeakHours;
import com.example.model.ReportRequest;
import com.example.model.ZoneFareStats;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Async;
import io.temporal.workflow.Promise;
import io.temporal.workflow.Workflow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

public class AnalyticalReportWorkflowImpl implements AnalyticalReportWorkflow {
    private static final Logger logger = LoggerFactory.getLogger(AnalyticalReportWorkflowImpl.class);

    private final ReportActivity activity = Workflow.newActivityStub(
            ReportActivity.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofMinutes(5))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .build())
                    .build());

    @Override
    public AnalyticalReport execute(ReportRequest request) {
        logger.info("Executing Workflow ...");

        // Stage 1: fan-out all 3 metrics in parallel
        Promise<MonthlyVolumes> monthlyVolumes = Async.function(activity::computeMonthlyVolumes, request);
        Promise<ZoneFareStats> zoneFareStats = Async.function(activity::computeZoneFareStats, request);
        Promise<PeakHours> peakHours = Async.function(activity::computePeakHours, request);

        // Wait for all to complete
        Promise.allOf(monthlyVolumes, zoneFareStats, peakHours).get();

        // Assemble report
        return new AnalyticalReport(
                monthlyVolumes.get(),
                zoneFareStats.get(),
                peakHours.get());
    }
}
