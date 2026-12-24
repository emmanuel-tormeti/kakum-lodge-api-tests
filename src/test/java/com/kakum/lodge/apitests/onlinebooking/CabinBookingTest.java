package com.kakum.lodge.apitests.onlinebooking;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import com.kakum.lodge.apitests.support.SentValues;
import io.restassured.response.Response;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Online booking")
class CabinBookingTest {

    private static final int NIGHTS = 3;
    private static final double ROUNDING = 0.001;

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("ONB-TP-001 A valid request for as many guests as the cabin sleeps is booked")
    void validRequestIsBooked() {
        long cabinId = data.newCabin();
        ObjectNode booking = RequestBodies.onlineBooking();
        double nightlyRate = RequestBodies.cabin().get("nightlyRate").doubleValue();

        Response created = api.bookOnline(cabinId, booking, LodgeData.newKey());

        CreatedBooking.idOf(created);
        created.then().header(LodgeApi.IDEMPOTENT_REPLAYED, nullValue());
        assertEquals(NIGHTS * nightlyRate, created.jsonPath().getDouble("totalPrice"), ROUNDING);
        assertEquals(cabinId, created.jsonPath().getLong("cabinId"));
        SentValues.assertReturned(booking, created);
        SentValues.assertReturned(booking, api.getCreated(created));
    }
}
