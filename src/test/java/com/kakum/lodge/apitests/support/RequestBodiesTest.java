package com.kakum.lodge.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.SimpleRequest;
import com.atlassian.oai.validator.report.ValidationReport;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.contract.ContractValidator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Request bodies")
class RequestBodiesTest {

    private static final long CABIN_ID = 7;
    private static final String ONLINE_BOOKINGS = "/api/cabins/" + CABIN_ID + "/bookings";

    private final OpenApiInteractionValidator validator = ContractValidator.create();

    @Test
    void cabinFollowsTheContract() {
        assertEquals(List.of(), errorsIn("/api/cabins", RequestBodies.cabin()));
    }

    @Test
    void frontDeskBookingFollowsTheContract() {
        assertEquals(List.of(),
                errorsIn("/api/bookings", RequestBodies.frontDeskBooking(CABIN_ID)));
    }

    @Test
    void onlineBookingFollowsTheContract() {
        assertEquals(List.of(), errorsIn(ONLINE_BOOKINGS, RequestBodies.onlineBooking()));
    }

    @Test
    void contractCheckNoticesARemovedField() {
        ObjectNode withoutPhone = RequestBodies.onlineBooking();
        withoutPhone.remove("phone");

        assertEquals(List.of("validation.request.body.schema.required"),
                errorsIn(ONLINE_BOOKINGS, withoutPhone));
    }

    @Test
    void changingOneBodyLeavesTheNextUnchanged() {
        ObjectNode original = RequestBodies.onlineBooking();
        RequestBodies.onlineBooking().put("guests", 0);

        assertEquals(original, RequestBodies.onlineBooking());
    }

    private List<String> errorsIn(String path, ObjectNode body) {
        SimpleRequest request = SimpleRequest.Builder.post(path)
                .withContentType("application/json")
                .withHeader("Idempotency-Key", UUID.randomUUID().toString())
                .withBody(body.toString())
                .build();
        return validator.validateRequest(request).getMessages().stream()
                .filter(message -> message.getLevel() == ValidationReport.Level.ERROR)
                .map(ValidationReport.Message::getKey)
                .toList();
    }
}
