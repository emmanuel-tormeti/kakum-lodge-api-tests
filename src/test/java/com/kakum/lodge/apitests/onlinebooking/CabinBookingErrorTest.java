package com.kakum.lodge.apitests.onlinebooking;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorNamingField;
import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static com.kakum.lodge.apitests.support.ErrorBodies.springError;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.response.Response;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Online booking errors")
class CabinBookingErrorTest {

    private static final String WITH_VALUE = "{displayName}: {0}";

    private final LodgeApi api = LodgeApi.forInvalidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"checkIn", "checkOut"})
    @DisplayName("ONB-TP-002 A missing date is refused")
    void missingDateIsRefused(String field) {
        ObjectNode booking = RequestBodies.onlineBooking();
        booking.remove(field);

        book(booking).then().spec(apiErrorNamingField(400, field));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"guestName", "phone"})
    @DisplayName("ONB-TP-003 An empty guest detail is refused")
    void emptyGuestDetailIsRefused(String field) {
        book(RequestBodies.onlineBooking().put(field, ""))
                .then().spec(apiErrorNamingField(400, field));
    }

    @Test
    @DisplayName("ONB-TP-004 A booking for no guests is refused")
    void zeroGuestsAreRefused() {
        book(RequestBodies.onlineBooking().put("guests", 0))
                .then().spec(apiErrorNamingField(400, "guests"));
    }

    @Test
    @DisplayName("ONB-TP-005 A missing number of guests is refused")
    void missingGuestsAreRefused() {
        ObjectNode booking = RequestBodies.onlineBooking();
        booking.remove("guests");

        book(booking).then().spec(springError(400));
    }

    @Test
    @DisplayName("ONB-TP-006 More guests than the cabin sleeps are refused")
    void tooManyGuestsAreRefused() {
        book(RequestBodies.onlineBooking().put("guests", 3))
                .then().spec(apiErrorNamingField(400, "guests"));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {"2030-03-10", "2030-03-09"})
    @DisplayName("ONB-TP-007 A check-out that is not after check-in on 2030-03-10 is refused")
    void checkOutNotAfterCheckInIsRefused(String checkOut) {
        book(RequestBodies.onlineBooking("2030-03-10", checkOut))
                .then().spec(apiErrorNamingField(400, "checkOut"));
    }

    @Test
    @DisplayName("ONB-TP-008 A missing Idempotency-Key is refused")
    void missingKeyIsRefused() {
        api.bookOnlineWithoutKey(data.newCabin(), RequestBodies.onlineBooking())
                .then().spec(apiErrorNamingField(400, LodgeApi.IDEMPOTENCY_KEY));
    }

    @ParameterizedTest(name = WITH_VALUE)
    @ValueSource(strings = {" ", "abc"})
    @DisplayName("ONB-TP-008 An Idempotency-Key that is not a UUID is refused")
    void unusableKeyIsRefused(String key) {
        api.bookOnline(data.newCabin(), RequestBodies.onlineBooking(), key)
                .then().spec(apiErrorNamingField(400, LodgeApi.IDEMPOTENCY_KEY));
    }

    @Test
    @DisplayName("ONB-TP-009 A date in another format is refused")
    void dateInAnotherFormatIsRefused() {
        book(RequestBodies.onlineBooking().put("checkIn", "10-03-2030"))
                .then().spec(springError(400));
    }

    @Test
    @DisplayName("ONB-TP-010 Malformed JSON is refused")
    void malformedJsonIsRefused() {
        book("{").then().spec(springError(400));
    }

    @Test
    @DisplayName("ONB-TP-011 A cabin id that is not a number is refused")
    void badCabinIdIsRefused() {
        api.bookOnline("abc", RequestBodies.onlineBooking(), LodgeData.newKey())
                .then().spec(springError(400));
    }

    @Test
    @DisplayName("ONB-TP-012 A booking for an unknown cabin is refused")
    void unknownCabinIsRefused() {
        api.bookOnline(data.unknownCabin(), RequestBodies.onlineBooking(), LodgeData.newKey())
                .then().spec(apiErrorWithoutFields(404));
    }

    private Response book(Object body) {
        return api.bookOnline(data.newCabin(), body, LodgeData.newKey());
    }
}
