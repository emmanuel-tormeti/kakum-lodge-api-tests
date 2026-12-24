package com.kakum.lodge.apitests.history;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static com.kakum.lodge.apitests.support.ErrorBodies.springError;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Booking history")
class BookingHistoryTest {

    // History outlives a deleted booking, so an id that was never used is needed.
    private static final long NEVER_USED_ID = Long.MAX_VALUE;

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("HIS-TP-001 An online booking starts an active history with its price")
    void onlineBookingStartsAnActiveHistory() {
        Response booking = bookOnline(data.newCabin());
        long id = CreatedBooking.idOf(booking);

        Response history = api.historyOf(id);

        history.then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo("ACTIVE"))
                .body("entries.change", contains("CREATED"));
        assertEquals(id, history.jsonPath().getLong("bookingId"));
        assertChargedPriceIsThePriceOf(booking, history);
    }

    @Test
    @DisplayName("HIS-TP-002 A front desk change is added without changing the price")
    void frontDeskChangeIsAddedWithoutChangingThePrice() {
        long cabinId = data.newCabin();
        Response booking = bookOnline(cabinId);
        long id = CreatedBooking.idOf(booking);
        ObjectNode twoNightsInsteadOfThree = RequestBodies.frontDeskBooking(cabinId)
                .put("checkIn", "2030-03-20")
                .put("checkOut", "2030-03-22");
        api.changeBooking(id, twoNightsInsteadOfThree).then().statusCode(200);

        Response history = api.historyOf(id);

        history.then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("entries.change", contains("CREATED", "UPDATED"));
        assertChargedPriceIsThePriceOf(booking, history);
    }

    @Test
    @DisplayName("HIS-TP-003 The history of a deleted booking ends with its removal")
    void historyOfADeletedBookingEndsWithItsRemoval() {
        long id = CreatedBooking.idOf(bookOnline(data.newCabin()));
        api.deleteBooking(id).then().statusCode(204);

        api.historyOf(id).then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo("REMOVED"))
                .body("entries[-1].change", equalTo("REMOVED"));
    }

    @Test
    @DisplayName("HIS-TP-004 The history of an unknown booking is not found")
    void historyOfAnUnknownBookingIsNotFound() {
        api.historyOf(NEVER_USED_ID).then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("HIS-TP-005 A booking id that is not a number is refused")
    void badBookingIdIsRefused() {
        LodgeApi.forInvalidRequests().historyOf("abc").then().spec(springError(400));
    }

    private Response bookOnline(long cabinId) {
        return api.bookOnline(cabinId, RequestBodies.onlineBooking(), LodgeData.newKey());
    }

    private static void assertChargedPriceIsThePriceOf(Response booking, Response history) {
        assertEquals(booking.jsonPath().getDouble("totalPrice"),
                history.jsonPath().getDouble("chargedPrice"));
    }
}
