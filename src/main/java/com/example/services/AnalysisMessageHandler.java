package com.example.services;

import com.example.model.ReportRequest;
import com.example.workflow.AnalyticalReportWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.vertx.core.Handler;
import io.vertx.core.eventbus.Message;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.example.model.Constants.ANALYSIS_WORKFLOW_ID;

public class AnalysisMessageHandler implements Handler<Message<JsonObject>> {
    public static final Logger logger = LoggerFactory.getLogger(AnalysisMessageHandler.class);
    private static final String TASK_QUEUE = "analysis-worker";
    private WorkflowClient workflowClient;

    public AnalysisMessageHandler(WorkflowClient workflowClient) {
        this.workflowClient = workflowClient;
    }


    @Override
    public void handle(Message<JsonObject> message) {
        logger.debug("Receive analysis message {}", message);
        JsonObject request = message.body();

        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setTaskQueue(TASK_QUEUE)
                .setWorkflowId(ANALYSIS_WORKFLOW_ID)
                .build();

        AnalyticalReportWorkflow workflow =
                workflowClient.newWorkflowStub(AnalyticalReportWorkflow.class, options);

        // Start workflow asynchronously
        ReportRequest reportRequest = new ReportRequest(request.getString("startDate"), request.getString("endDate"));

        WorkflowClient.start(workflow::execute, reportRequest);

        String workflowId = options.getWorkflowId();
        logger.info("Started workflow: {}", workflowId);
    }
}
