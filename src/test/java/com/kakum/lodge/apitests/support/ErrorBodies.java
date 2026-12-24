package com.kakum.lodge.apitests.support;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;

/**
 * The API answers errors with two different bodies: its own ApiError and the Spring default.
 */
public final class ErrorBodies {

    private ErrorBodies() {
    }

    public static ResponseSpecification apiErrorNaming(int status, String field) {
        return apiError(status).expectBody("fields", hasKey(field)).build();
    }

    public static ResponseSpecification apiErrorWithoutFields(int status) {
        return apiError(status).expectBody("fields", anEmptyMap()).build();
    }

    public static ResponseSpecification springError(int status) {
        return error(status)
                .expectBody("path", notNullValue())
                .expectBody("$", not(hasKey("message")))
                .expectBody("$", not(hasKey("fields")))
                .build();
    }

    private static ResponseSpecBuilder apiError(int status) {
        return error(status).expectBody("message", notNullValue());
    }

    private static ResponseSpecBuilder error(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectBody("timestamp", notNullValue())
                .expectBody("status", equalTo(status))
                .expectBody("error", notNullValue());
    }
}
