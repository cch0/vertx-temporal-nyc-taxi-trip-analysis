package com.example.services;

import com.example.model.AnalyticalReport;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowStub;
import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.Message;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.example.model.Constants.WORKFLOW_ID;

public class WorkflowResultHandler implements Handler<Message<JsonObject>> {
    public static final Logger logger = LoggerFactory.getLogger(WorkflowResultHandler.class);
    private WorkflowClient workflowClient;
    private Vertx vertx;

    public WorkflowResultHandler(Vertx vertx, WorkflowClient workflowClient) {
        this.vertx = vertx;
        this.workflowClient = workflowClient;
    }

    @Override
    public void handle(Message<JsonObject> message) {
        JsonObject body = message.body();
        String workflowId = body.getString(WORKFLOW_ID);

        vertx.executeBlocking(() -> {
            WorkflowStub stub = workflowClient.newUntypedWorkflowStub(workflowId);
            return stub.getResult(AnalyticalReport.class);
        }).onSuccess(report -> {
            message.reply(JsonObject.mapFrom(report));
        }).onFailure(err -> {
            message.fail(500, err.getMessage());
        });
    }
}
