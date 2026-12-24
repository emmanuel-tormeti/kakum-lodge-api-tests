package com.kakum.lodge.apitests;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import com.kakum.lodge.apitests.support.SentValues;
import io.qameta.allure.Feature;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.List;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * F1 and F4 assert the correct behaviour, so they fail until the API is fixed. F2 and F3 assert
 * limits that the API documents. See section 13 of docs/test-plan.md.
 */
@Feature("Known findings")
@DisplayName("Known findings")
class KnownFindingsTest {

    private static final String KNOWN_DEFECT = "known-defect";
    private static final int MORE_THAN_THE_CABIN_SLEEPS = 9;

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @Tag(KNOWN_DEFECT)
    @DisplayName("F1 The front desk cannot book dates that are already booked")
    void frontDeskCannotBookDatesAlreadyBooked() {
        long cabinId = data.newCabin();
        long onlineId = CreatedBooking.idOf(api.bookOnline(
                cabinId, RequestBodies.onlineBooking(), LodgeData.newKey()));

        // A different guest, so that this is an overlap and not the repeated request of F3.
        Response overlapping = api.bookAtFrontDesk(RequestBodies.frontDeskBooking(cabinId)
                .put("guestName", "Other Guest"));

        assertEquals(409, overlapping.statusCode(),
                "POST /api/bookings must refuse dates that are already booked");
        assertEquals(List.of(onlineId), data.bookingIdsIn(cabinId));
    }

    @Test
    @Tag(KNOWN_DEFECT)
    @DisplayName("F1 The front desk cannot move a booking onto dates that are already booked")
    void frontDeskCannotMoveABookingOntoBookedDates() {
        long cabinId = data.newCabin();
        ObjectNode booked = RequestBodies.frontDeskBooking(cabinId);
        book(booked);
        ObjectNode laterBooking = RequestBodies.frontDeskBooking(cabinId)
                .put("checkIn", "2030-03-13")
                .put("checkOut", "2030-03-15");
        long laterId = book(laterBooking);

        Response moved = api.changeBooking(laterId, booked);

        assertEquals(409, moved.statusCode(),
                "PUT /api/bookings/{id} must refuse dates that are already booked");
        SentValues.assertReturned(laterBooking, api.getBooking(laterId));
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
    @Tag(KNOWN_DEFECT)
    @DisplayName("F4 The history of a front desk booking follows the contract")
    void historyOfAFrontDeskBookingFollowsTheContract() {
        long id = book(RequestBodies.frontDeskBooking(data.newCabin()));

        api.historyOf(id).then().statusCode(200).contentType(ContentType.JSON);
    }

    private long book(ObjectNode booking) {
        return CreatedBooking.idOf(api.bookAtFrontDesk(booking));
    }

    private void assertOnlyBookingHasTooManyGuests(long cabinId) {
        api.bookingsOf(cabinId).then()
                .body("guests", contains(MORE_THAN_THE_CABIN_SLEEPS));
    }
}
