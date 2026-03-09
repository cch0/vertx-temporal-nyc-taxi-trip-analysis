package com.example.verticles;

import com.example.activity.ReportActivityImpl;
import com.example.services.AnalysisMessageHandler;
import com.example.services.WorkflowResultHandler;
import com.example.services.WorkflowStatusCheckerHandler;
import com.example.workflow.AnalyticalReportWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.Properties;

public class WorkflowVerticle extends AbstractVerticle {
    private static final Logger logger = LoggerFactory.getLogger(WorkflowVerticle.class);

    private WorkerFactory workerFactory;
    private WorkflowClient workflowClient;
    private AnalysisMessageHandler messageHandler;
    private WorkflowResultHandler resultHandler;
    private WorkflowStatusCheckerHandler statusCheckerHandler;

    @Override
    public void start(Promise<Void> startPromise) {
        logger.info("Starting WorkflowVerticle");

        try {
            WorkflowServiceStubs serviceStubs = WorkflowServiceStubs.newServiceStubs(
                    WorkflowServiceStubsOptions.newBuilder()
                            .setTarget("localhost:7233")
                            .build());

            this.workflowClient = WorkflowClient.newInstance(serviceStubs);

            DataSource dataSource = createDataSource();

            workerFactory = WorkerFactory.newInstance(workflowClient);
            Worker worker = workerFactory.newWorker("analysis-worker");
            worker.registerWorkflowImplementationTypes(AnalyticalReportWorkflowImpl.class);
            worker.registerActivitiesImplementations(new ReportActivityImpl(dataSource));

            workerFactory.start();

            this.messageHandler = new AnalysisMessageHandler(workflowClient);
            this.resultHandler = new WorkflowResultHandler(vertx, workflowClient);
            this.statusCheckerHandler = new WorkflowStatusCheckerHandler(vertx, workflowClient);

            this.vertx.eventBus().consumer("analysis", this.messageHandler);
            this.vertx.eventBus().consumer("report", this.resultHandler);
            this.vertx.eventBus().consumer("status", this.statusCheckerHandler);

            startPromise.complete();
            logger.info("Successfully started WorkflowVerticle");
        } catch (Exception e) {
            startPromise.fail(e);
            logger.error("Failed to start WorkflowVerticle", e);
        }
    }

    @Override
    public void stop(Promise<Void> stopPromise) {
        logger.info("Stopping WorkflowVerticle");
        if (workerFactory != null) {
            workerFactory.shutdown();
        }
        stopPromise.complete();
    }

    private DataSource createDataSource() {
        Properties props = new Properties();
        props.setProperty("user", "temporal");
        props.setProperty("password", "temporal");
        return new com.clickhouse.jdbc.DataSourceImpl("jdbc:ch://localhost:8123", props);
    }
}
