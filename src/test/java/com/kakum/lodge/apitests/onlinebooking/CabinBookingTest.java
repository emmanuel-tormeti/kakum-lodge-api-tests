package com.kakum.lodge.apitests.onlinebooking;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Online booking")
class CabinBookingTest {

    private static final double THREE_NIGHTS_AT_100 = 300;

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("ONB-TP-001 A valid request for as many guests as the cabin sleeps is booked")
    void validRequestIsBooked() {
        long cabinId = data.newCabin();
        ObjectNode booking = RequestBodies.onlineBooking();

        Response created = api.bookOnline(cabinId, booking, LodgeData.newKey());

        created.then()
                .statusCode(201)
                .header(LodgeApi.IDEMPOTENT_REPLAYED, nullValue());
        assertEquals(THREE_NIGHTS_AT_100, created.jsonPath().getDouble("totalPrice"));
        assertHoldsTheBooking(created, cabinId, booking);

        long id = created.jsonPath().getLong("id");
        assertEquals("/api/bookings/" + id, LodgeApi.locationPath(created));

        Response fetched = api.getCreated(created);
        fetched.then().statusCode(200);
        assertEquals(id, fetched.jsonPath().getLong("id"));
        assertHoldsTheBooking(fetched, cabinId, booking);
    }

    private static void assertHoldsTheBooking(Response response, long cabinId, ObjectNode sent) {
        response.then()
                .contentType(ContentType.JSON)
                .body("checkIn", equalTo(sent.get("checkIn").textValue()))
                .body("checkOut", equalTo(sent.get("checkOut").textValue()))
                .body("guests", equalTo(sent.get("guests").intValue()))
                .body("guestName", equalTo(sent.get("guestName").textValue()))
                .body("phone", equalTo(sent.get("phone").textValue()));
        assertEquals(cabinId, response.jsonPath().getLong("cabinId"));
    }
}
