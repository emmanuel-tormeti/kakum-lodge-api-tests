package com.kakum.lodge.apitests.support;

import com.kakum.lodge.apitests.config.ConfigFile;
import io.restassured.response.Response;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class ConcurrentRequests {

    private static final String TIMEOUT_KEY = "concurrent.timeout.seconds";

    private ConcurrentRequests() {
    }

    public static List<Response> sendBoth(Callable<Response> first, Callable<Response> second)
            throws Exception {
        long timeout = Long.parseLong(ConfigFile.load().required(TIMEOUT_KEY));
        CyclicBarrier bothReady = new CyclicBarrier(2);
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            Future<Response> firstAnswer = threads.submit(after(bothReady, first));
            Future<Response> secondAnswer = threads.submit(after(bothReady, second));
            try {
                return List.of(firstAnswer.get(timeout, TimeUnit.SECONDS),
                        secondAnswer.get(timeout, TimeUnit.SECONDS));
            } catch (TimeoutException e) {
                // Closing the executor would otherwise wait for the stuck request.
                threads.shutdownNow();
                throw e;
            }
        }
    }

    private static Callable<Response> after(CyclicBarrier barrier, Callable<Response> request) {
        return () -> {
            barrier.await();
            return request.call();
        };
    }
}
