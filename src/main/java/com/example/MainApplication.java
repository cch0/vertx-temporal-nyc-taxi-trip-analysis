package com.example;

import com.example.verticles.AppVerticle;
import com.example.verticles.WorkflowVerticle;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class MainApplication {
    private static final Logger logger = LoggerFactory.getLogger(MainApplication.class);

    public static void main(String[] args) {

        VertxOptions vertxOptions = createVertxOptions();
        Vertx vertx = Vertx.vertx(vertxOptions);

        List<Future<String>> futures = new ArrayList<>();
        futures.add(vertx.deployVerticle(new AppVerticle()));
        futures.add(vertx.deployVerticle(new WorkflowVerticle()));

        Future.join(futures)
                .onComplete(ar -> {
                    if (ar.succeeded()) {
                        logger.info("Application started successfully");
                    } else {
                        logger.error("Failed to start application", ar.cause());
                    }
                });

    }

    protected static VertxOptions createVertxOptions() {
        return new VertxOptions()
                ;
    }
}
