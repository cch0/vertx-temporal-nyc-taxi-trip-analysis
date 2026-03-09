package com.example.workflow;

import com.example.model.AnalyticalReport;
import com.example.model.ReportRequest;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface AnalyticalReportWorkflow {

    @WorkflowMethod
    AnalyticalReport execute(ReportRequest request);
}
