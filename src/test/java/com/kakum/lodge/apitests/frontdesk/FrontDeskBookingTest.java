package com.kakum.lodge.apitests.frontdesk;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import com.kakum.lodge.apitests.support.SentValues;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.List;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Front desk booking")
class FrontDeskBookingTest {

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("FDB-TP-001 The list of all bookings contains a new booking")
    void listOfAllBookingsContainsANewBooking() {
        long id = book(data.newCabin());

        Response bookings = api.allBookings();

        assertThat(idsIn(bookings), hasItem(id));
    }

    @Test
    @DisplayName("FDB-TP-002 The list for one cabin holds only that cabin's bookings")
    void listForOneCabinHoldsOnlyItsBookings() {
        long cabinId = data.newCabin();
        long id = book(cabinId);
        book(data.newCabin());

        Response bookings = api.bookingsOf(cabinId);

        assertEquals(List.of(id), idsIn(bookings));
        assertEquals(List.of(cabinId), bookings.jsonPath().getList("cabinId", Long.class));
    }

    @Test
    @DisplayName("FDB-TP-003 The list for an unknown cabin is empty")
    void listForAnUnknownCabinIsEmpty() {
        assertEquals(List.of(), idsIn(api.bookingsOf(data.unknownCabin())));
    }

    @Test
    @DisplayName("FDB-TP-005 A valid request is booked")
    void validRequestIsBooked() {
        ObjectNode booking = RequestBodies.frontDeskBooking(data.newCabin());

        Response created = api.bookAtFrontDesk(booking);

        CreatedBooking.idOf(created);
        SentValues.assertReturned(booking, created);
        SentValues.assertReturned(booking, api.getCreated(created));
    }

    @Test
    @DisplayName("FDB-TP-014 A booking can be read")
    void bookingCanBeRead() {
        ObjectNode booking = RequestBodies.frontDeskBooking(data.newCabin());
        long id = CreatedBooking.idOf(api.bookAtFrontDesk(booking));

        assertIsTheBooking(id, booking, api.getBooking(id));
    }

    @Test
    @DisplayName("FDB-TP-017 New dates are stored")
    void newDatesAreStored() {
        long cabinId = data.newCabin();
        long id = book(cabinId);
        ObjectNode change = RequestBodies.frontDeskBooking(cabinId)
                .put("checkIn", "2030-03-20")
                .put("checkOut", "2030-03-22");

        Response changed = api.changeBooking(id, change);

        assertIsTheBooking(id, change, changed);
        assertIsTheBooking(id, change, api.getBooking(id));
    }

    @Test
    @DisplayName("FDB-TP-024 A deleted booking is gone")
    void deletedBookingIsGone() {
        long id = book(data.newCabin());

        api.deleteBooking(id).then().statusCode(204).body(emptyString());

        api.getBooking(id).then().spec(apiErrorWithoutFields(404));
    }

    private long book(long cabinId) {
        return CreatedBooking.idOf(
                api.bookAtFrontDesk(RequestBodies.frontDeskBooking(cabinId)));
    }

    private static List<Long> idsIn(Response bookings) {
        bookings.then().statusCode(200).contentType(ContentType.JSON);
        return bookings.jsonPath().getList("id", Long.class);
    }

    private static void assertIsTheBooking(long id, ObjectNode expected, Response response) {
        response.then().statusCode(200);
        assertEquals(id, response.jsonPath().getLong("id"));
        SentValues.assertReturned(expected, response);
    }
}
