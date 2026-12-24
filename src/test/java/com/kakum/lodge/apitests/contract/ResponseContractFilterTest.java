package com.kakum.lodge.apitests.contract;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.atlassian.oai.validator.restassured.OpenApiValidationFilter.OpenApiValidationException;
import io.restassured.builder.ResponseBuilder;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Response contract filter")
class ResponseContractFilterTest {

    private static final String INVALID_REQUEST = "{}";

    private final Filter filter = new ResponseContractFilter(ContractValidator.create());

    @Test
    void acceptsAnInvalidRequestWhenTheAnswerFollowsTheContract() {
        assertEquals(400, answerWith("""
                {"status": 400, "fields": {"checkIn": "must not be null"}}""").statusCode());
    }

    @Test
    void rejectsAnAnswerThatBreaksTheContract() {
        assertThrows(OpenApiValidationException.class, () -> answerWith("""
                {"status": "four hundred"}"""));
    }

    // The second filter answers in place of a server, so nothing is sent.
    private Response answerWith(String body) {
        return given()
                .filter(filter)
                .filter((request, expected, context) -> new ResponseBuilder()
                        .setStatusCode(400)
                        .setContentType(ContentType.JSON)
                        .setBody(body)
                        .build())
                .contentType(ContentType.JSON)
                .body(INVALID_REQUEST)
                .post("/api/cabins/{cabinId}/bookings", "abc");
    }
}
