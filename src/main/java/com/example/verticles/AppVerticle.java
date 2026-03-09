package com.example.verticles;


import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.example.model.Constants.ANALYSIS_WORKFLOW_ID;
import static com.example.model.Constants.STATUS;
import static com.example.model.Constants.WORKFLOW_ID;

public class AppVerticle extends AbstractVerticle {
    private static final Logger logger = LoggerFactory.getLogger(AppVerticle.class);

    Router router;

    @Override
    public void start(Promise<Void> startPromise) {
        logger.info("Starting AppVerticle");

        router = Router.router(vertx);

        this.configureTrigger();
        this.configureRetrieve();

        vertx.createHttpServer()
                .requestHandler(router)
                .listen(8080)
                .onComplete(ar -> {
                    if (ar.succeeded()) {
                        startPromise.complete();
                        logger.info("Successfully started AppVerticle");
                    } else {
                        startPromise.fail(ar.cause());
                        logger.warn("Failed to start AppVerticle");
                    }
                });
    }

    protected void configureTrigger() {
        router.post("/api/analysis").handler(routingContext -> {
            routingContext.request().bodyHandler(buffer -> {
                JsonObject json = buffer.toJsonObject();
                JsonObject statusRequest = new JsonObject();
                statusRequest.put(WORKFLOW_ID, ANALYSIS_WORKFLOW_ID);

                this.vertx.eventBus().<JsonObject>request("status", statusRequest)
                        .onComplete(asyncResult -> {
                            if (asyncResult.succeeded()) {
                                JsonObject statusResponse = asyncResult.result().body();
                                if ("running".equalsIgnoreCase(statusResponse.getString(STATUS))) {
                                    routingContext.response().setStatusCode(409)
                                            .putHeader("content-type", "application/json")
                                            .end("{\"message\": \"already running\"}");
                                }

                                this.publishWorkflowRequest(json);

                                routingContext.response().setStatusCode(202)
                                        .putHeader("content-type", "application/json")
                                        .end("{\"message\": \"acknowledged\"}");
                            } else {

                            }
                        });
            });


        });
    }

    protected void publishWorkflowRequest(JsonObject request) {
        JsonObject message = new JsonObject();
        message.put("startDate", request.getString("startDate"));
        message.put("endDate", request.getString("endDate"));

        this.vertx.eventBus().publish("analysis", message);
    }

    protected void configureRetrieve() {
        router.get("/api/analysis/:workflowId").handler(routingContext -> {
            String workflowId = routingContext.pathParam(WORKFLOW_ID);

            if (workflowId == null) {
                routingContext.response().setStatusCode(404).putHeader("content-type", "application/json").end(
                        new JsonObject().put("message", "workflowId is required").toString()
                );
            }

            JsonObject request = new JsonObject();
            request.put(WORKFLOW_ID, workflowId);

            vertx.eventBus().<JsonObject>request("report", request).onComplete(asyncResult -> {
                if (asyncResult.succeeded()) {
                    routingContext.response().setStatusCode(200).putHeader("content-type", "application/json")
                            .end(asyncResult.result().body().encode());
                } else {
                    routingContext.response().setStatusCode(500).putHeader("content-type", "application/json")
                            .end(new JsonObject().put("message",
                                    asyncResult.cause().getMessage()).toString());
                }
            });

        });
    }
}
