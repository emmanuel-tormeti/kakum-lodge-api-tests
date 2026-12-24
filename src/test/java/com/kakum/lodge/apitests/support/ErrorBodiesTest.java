package com.kakum.lodge.apitests.support;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.restassured.builder.ResponseBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Error bodies")
class ErrorBodiesTest {

    private static final String NAMING_GUESTS = """
            {"timestamp": "2030-01-01T00:00:00Z", "status": 400, "error": "Bad Request",
             "message": "Validation failed", "fields": {"guests": "too many"}}""";
    private static final String WITHOUT_FIELDS = """
            {"timestamp": "2030-01-01T00:00:00Z", "status": 400, "error": "Bad Request",
             "message": "Refused", "fields": {}}""";
    private static final String SPRING_DEFAULT = """
            {"timestamp": "2030-01-01T00:00:00Z", "status": 400, "error": "Bad Request",
             "path": "/api/cabins/abc"}""";

    @Test
    void apiErrorNamingAFieldNeedsThatField() {
        ResponseSpecification namesGuests = ErrorBodies.apiErrorNamingField(400, "guests");

        assertAccepts(namesGuests, NAMING_GUESTS);
        assertRejects(namesGuests, WITHOUT_FIELDS);
        assertRejects(namesGuests, SPRING_DEFAULT);
    }

    @Test
    void apiErrorWithoutFieldsNeedsAnEmptyObject() {
        ResponseSpecification withoutFields = ErrorBodies.apiErrorWithoutFields(400);

        assertAccepts(withoutFields, WITHOUT_FIELDS);
        assertRejects(withoutFields, NAMING_GUESTS);
        assertRejects(withoutFields, SPRING_DEFAULT);
    }

    @Test
    void springErrorRefusesAnApiError() {
        ResponseSpecification springError = ErrorBodies.springError(400);

        assertAccepts(springError, SPRING_DEFAULT);
        assertRejects(springError, WITHOUT_FIELDS);
    }

    private static void assertAccepts(ResponseSpecification expected, String body) {
        assertDoesNotThrow(() -> answer(body).then().spec(expected));
    }

    private static void assertRejects(ResponseSpecification expected, String body) {
        assertThrows(AssertionError.class, () -> answer(body).then().spec(expected));
    }

    private static Response answer(String body) {
        return new ResponseBuilder()
                .setStatusCode(400)
                .setContentType(ContentType.JSON)
                .setBody(body)
                .build();
    }
}
