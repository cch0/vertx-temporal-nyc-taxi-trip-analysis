package com.example.services;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowNotFoundException;
import io.temporal.client.WorkflowStub;
import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.Message;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.example.model.Constants.WORKFLOW_ID;

public class WorkflowStatusCheckerHandler implements Handler<Message<JsonObject>> {
    public static final Logger logger = LoggerFactory.getLogger(WorkflowStatusCheckerHandler.class);
    private WorkflowClient workflowClient;
    private Vertx vertx;

    public WorkflowStatusCheckerHandler(Vertx vertx, WorkflowClient workflowClient) {
        this.vertx = vertx;
        this.workflowClient = workflowClient;
    }

    @Override
    public void handle(Message<JsonObject> message) {
        JsonObject body = message.body();
        String workflowId = body.getString(WORKFLOW_ID);

        this.vertx.executeBlocking(() -> {
            JsonObject response = new JsonObject();

            try {
                WorkflowStub stub = workflowClient.newUntypedWorkflowStub(workflowId);

                switch (stub.describe().getStatus()) {
                    case WORKFLOW_EXECUTION_STATUS_RUNNING:
                        response.put("status", "running");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_UNSPECIFIED:
                        response.put("status", "unspecified");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_COMPLETED:
                        response.put("status", "completed");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_FAILED:
                        response.put("status", "failed");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_CANCELED:
                        response.put("status", "cancelled");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_TERMINATED:
                        response.put("status", "terminated");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_CONTINUED_AS_NEW:
                        response.put("status", "continues");
                        break;
                    case WORKFLOW_EXECUTION_STATUS_TIMED_OUT:
                        response.put("status", "timed out");
                        break;
                }
            } catch (WorkflowNotFoundException e) {
                // no workflow with this ID exists — safe to start
                response.put("status", "not found");
            }

            return response;
        }).onSuccess(message::reply).onFailure(err -> {
            message.fail(500, err.getMessage());
        });
    }
}
