package com.kakum.lodge.apitests.frontdesk;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorNamingField;
import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static com.kakum.lodge.apitests.support.ErrorBodies.springError;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.response.Response;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Front desk booking errors")
class FrontDeskBookingErrorTest {

    private static final String WITH_VALUE = "{displayName}: {0}";
    private static final String BAD_ID = "abc";
    private static final String MALFORMED_JSON = "{";

    private final LodgeApi api = LodgeApi.forInvalidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("FDB-TP-004 A list for a cabin id that is not a number is refused")
    void listForABadCabinIdIsRefused() {
        api.bookingsOf(BAD_ID).then().spec(springError(400));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"cabinId", "checkIn", "checkOut"})
    @DisplayName("FDB-TP-006 A booking with a missing field is refused")
    void bookingWithAMissingFieldIsRefused(String field) {
        api.bookAtFrontDesk(bookingWithout(field)).then().spec(apiErrorNamingField(400, field));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"guestName", "phone"})
    @DisplayName("FDB-TP-007 A booking with an empty guest detail is refused")
    void bookingWithAnEmptyGuestDetailIsRefused(String field) {
        api.bookAtFrontDesk(booking().put(field, "")).then().spec(apiErrorNamingField(400, field));
    }

    @Test
    @DisplayName("FDB-TP-008 A booking for no guests is refused")
    void bookingForNoGuestsIsRefused() {
        api.bookAtFrontDesk(booking().put("guests", 0))
                .then().spec(apiErrorNamingField(400, "guests"));
    }

    @Test
    @DisplayName("FDB-TP-009 A booking without a number of guests is refused")
    void bookingWithoutGuestsIsRefused() {
        api.bookAtFrontDesk(bookingWithout("guests")).then().spec(springError(400));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"2030-03-10", "2030-03-09"})
    @DisplayName("FDB-TP-010 A check-out that is not after check-in on 2030-03-10 is refused")
    void bookingWithCheckOutNotAfterCheckInIsRefused(String checkOut) {
        api.bookAtFrontDesk(booking().put("checkIn", "2030-03-10").put("checkOut", checkOut))
                .then().spec(apiErrorWithoutFields(400));
    }

    @Test
    @DisplayName("FDB-TP-011 A booking with a date in another format is refused")
    void bookingWithADateInAnotherFormatIsRefused() {
        api.bookAtFrontDesk(booking().put("checkIn", "10-03-2030")).then().spec(springError(400));
    }

    @Test
    @DisplayName("FDB-TP-012 A booking in malformed JSON is refused")
    void bookingInMalformedJsonIsRefused() {
        api.bookAtFrontDesk(MALFORMED_JSON).then().spec(springError(400));
    }

    @Test
    @DisplayName("FDB-TP-013 A booking for an unknown cabin is refused")
    void bookingForAnUnknownCabinIsRefused() {
        api.bookAtFrontDesk(RequestBodies.frontDeskBooking(data.unknownCabin()))
                .then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("FDB-TP-015 An unknown booking is not found")
    void unknownBookingIsNotFound() {
        api.getBooking(data.unknownBooking()).then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("FDB-TP-016 Reading a booking id that is not a number is refused")
    void readingABadIdIsRefused() {
        api.getBooking(BAD_ID).then().spec(springError(400));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"cabinId", "checkIn", "checkOut"})
    @DisplayName("FDB-TP-018 A change with a missing field is refused")
    void changeWithAMissingFieldIsRefused(String field) {
        changeOwnBooking(bookingWithout(field)).then().spec(apiErrorNamingField(400, field));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"guestName", "phone"})
    @DisplayName("FDB-TP-018 A change with an empty guest detail is refused")
    void changeWithAnEmptyGuestDetailIsRefused(String field) {
        changeOwnBooking(booking().put(field, "")).then().spec(apiErrorNamingField(400, field));
    }

    @Test
    @DisplayName("FDB-TP-018 A change to no guests is refused")
    void changeToNoGuestsIsRefused() {
        changeOwnBooking(booking().put("guests", 0))
                .then().spec(apiErrorNamingField(400, "guests"));
    }

    @Test
    @DisplayName("FDB-TP-019 A change without a number of guests is refused")
    void changeWithoutGuestsIsRefused() {
        changeOwnBooking(bookingWithout("guests")).then().spec(springError(400));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"2030-03-10", "2030-03-09"})
    @DisplayName("FDB-TP-020 A change to a check-out not after check-in on 2030-03-10 is refused")
    void changeToCheckOutNotAfterCheckInIsRefused(String checkOut) {
        changeOwnBooking(booking().put("checkIn", "2030-03-10").put("checkOut", checkOut))
                .then().spec(apiErrorWithoutFields(400));
    }

    @Test
    @DisplayName("FDB-TP-021 Changing a booking id that is not a number is refused")
    void changingABadIdIsRefused() {
        api.changeBooking(BAD_ID, booking()).then().spec(springError(400));
    }

    @Test
    @DisplayName("FDB-TP-021 A change in malformed JSON is refused")
    void changeInMalformedJsonIsRefused() {
        changeOwnBooking(MALFORMED_JSON).then().spec(springError(400));
    }

    @Test
    @DisplayName("FDB-TP-021 A change with a date in another format is refused")
    void changeWithADateInAnotherFormatIsRefused() {
        changeOwnBooking(booking().put("checkIn", "10-03-2030")).then().spec(springError(400));
    }

    @Test
    @DisplayName("FDB-TP-022 Changing an unknown booking is refused")
    void changingAnUnknownBookingIsRefused() {
        api.changeBooking(data.unknownBooking(), booking()).then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("FDB-TP-023 Moving a booking to an unknown cabin is refused")
    void movingABookingToAnUnknownCabinIsRefused() {
        changeOwnBooking(RequestBodies.frontDeskBooking(data.unknownCabin()))
                .then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("FDB-TP-025 Deleting an unknown booking is refused")
    void deletingAnUnknownBookingIsRefused() {
        api.deleteBooking(data.unknownBooking()).then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("FDB-TP-026 Deleting a booking id that is not a number is refused")
    void deletingABadIdIsRefused() {
        api.deleteBooking(BAD_ID).then().spec(springError(400));
    }

    private ObjectNode booking() {
        return RequestBodies.frontDeskBooking(data.newCabin());
    }

    private ObjectNode bookingWithout(String field) {
        ObjectNode booking = booking();
        booking.remove(field);
        return booking;
    }

    private Response changeOwnBooking(Object change) {
        long id = CreatedBooking.idOf(api.bookAtFrontDesk(booking()));
        return api.changeBooking(id, change);
    }
}
