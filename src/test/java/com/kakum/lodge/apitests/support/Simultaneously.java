package com.kakum.lodge.apitests.support;

import io.restassured.response.Response;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class Simultaneously {

    private Simultaneously() {
    }

    public static List<Response> send(Callable<Response> first, Callable<Response> second)
            throws Exception {
        CyclicBarrier bothReady = new CyclicBarrier(2);
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            Future<Response> firstAnswer = threads.submit(after(bothReady, first));
            Future<Response> secondAnswer = threads.submit(after(bothReady, second));
            return List.of(firstAnswer.get(), secondAnswer.get());
        }
    }

    private static Callable<Response> after(CyclicBarrier barrier, Callable<Response> request) {
        return () -> {
            barrier.await();
            return request.call();
        };
    }
}
