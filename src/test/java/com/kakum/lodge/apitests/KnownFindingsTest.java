package com.kakum.lodge.apitests;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.atlassian.oai.validator.report.ValidationReport;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter.OpenApiValidationException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.qameta.allure.Feature;
import io.restassured.http.ContentType;
import java.util.List;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * These tests pass while a known problem exists. A failure means that the API has changed:
 * review the finding in section 13 of docs/test-plan.md, then update it with its test.
 */
@Feature("Known findings")
@DisplayName("Known findings")
class KnownFindingsTest {

    private static final int MORE_THAN_THE_CABIN_SLEEPS = 9;

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("F1 The front desk can book dates that are already booked")
    void frontDeskCanBookDatesAlreadyBooked() {
        long cabinId = data.newCabin();
        long onlineId = CreatedBooking.idOf(api.bookOnline(
                cabinId, RequestBodies.onlineBooking(), LodgeData.newKey()));

        long overlappingId = book(RequestBodies.frontDeskBooking(cabinId)
                .put("guestName", "Other Guest"));

        assertThat(data.bookingIdsIn(cabinId), containsInAnyOrder(onlineId, overlappingId));
    }

    @Test
    @DisplayName("F1 The front desk can move a booking onto dates that are already booked")
    void frontDeskCanMoveABookingOntoBookedDates() {
        long cabinId = data.newCabin();
        ObjectNode booked = RequestBodies.frontDeskBooking(cabinId);
        book(booked);
        long movedId = book(RequestBodies.frontDeskBooking(cabinId)
                .put("checkIn", "2030-03-13")
                .put("checkOut", "2030-03-15"));

        api.changeBooking(movedId, booked).then().statusCode(200);

        String checkIn = booked.get("checkIn").textValue();
        String checkOut = booked.get("checkOut").textValue();
        api.bookingsOf(cabinId).then()
                .body("checkIn", contains(checkIn, checkIn))
                .body("checkOut", contains(checkOut, checkOut));
    }

    @Test
    @DisplayName("F2 The front desk can book more guests than the cabin sleeps")
    void frontDeskCanBookTooManyGuests() {
        long cabinId = data.newCabin();

        book(RequestBodies.frontDeskBooking(cabinId).put("guests", MORE_THAN_THE_CABIN_SLEEPS));

        assertOnlyBookingHasTooManyGuests(cabinId);
    }

    @Test
    @DisplayName("F2 The front desk can change a booking to more guests than the cabin sleeps")
    void frontDeskCanChangeABookingToTooManyGuests() {
        long cabinId = data.newCabin();
        ObjectNode booking = RequestBodies.frontDeskBooking(cabinId);
        long id = book(booking);

        api.changeBooking(id, booking.put("guests", MORE_THAN_THE_CABIN_SLEEPS))
                .then().statusCode(200);

        assertOnlyBookingHasTooManyGuests(cabinId);
    }

    @Test
    @DisplayName("F3 Repeating a front desk request creates a second booking")
    void repeatingAFrontDeskRequestCreatesASecondBooking() {
        long cabinId = data.newCabin();
        ObjectNode booking = RequestBodies.frontDeskBooking(cabinId);

        long firstId = book(booking);
        long secondId = book(booking);

        assertThat(data.bookingIdsIn(cabinId), containsInAnyOrder(firstId, secondId));
    }

    @Test
    @DisplayName("F4 The history of a front desk booking has no price, which breaks the contract")
    void historyOfAFrontDeskBookingBreaksTheContract() {
        long id = book(RequestBodies.frontDeskBooking(data.newCabin()));

        LodgeApi.withoutContractCheck().historyOf(id).then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", hasEntry(equalTo("chargedPrice"), nullValue()));

        OpenApiValidationException breach = assertThrows(OpenApiValidationException.class,
                () -> api.historyOf(id));
        assertEquals(List.of("validation.response.body.schema.type"),
                breach.getValidationReport().getMessages().stream()
                        .map(ValidationReport.Message::getKey)
                        .toList());
    }

    private long book(ObjectNode booking) {
        return CreatedBooking.idOf(api.bookAtFrontDesk(booking));
    }

    private void assertOnlyBookingHasTooManyGuests(long cabinId) {
        api.bookingsOf(cabinId).then()
                .body("guests", contains(MORE_THAN_THE_CABIN_SLEEPS));
    }
}
