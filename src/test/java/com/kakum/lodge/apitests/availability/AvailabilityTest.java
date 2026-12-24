package com.kakum.lodge.apitests.availability;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorNamingField;
import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static com.kakum.lodge.apitests.support.ErrorBodies.springError;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Availability")
class AvailabilityTest {

    private static final String BOOKED_FROM = "2030-03-10";
    private static final String BOOKED_UNTIL = "2030-03-13";

    private final LodgeApi api = LodgeApi.forValidRequests();
    private final LodgeApi invalidApi = LodgeApi.forInvalidRequests();
    private final ObjectNode booking = RequestBodies.onlineBooking(BOOKED_FROM, BOOKED_UNTIL);

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("AVL-TP-001 Dates without a booking are available")
    void datesWithoutABookingAreAvailable() {
        long cabinId = cabinWithOneBooking();

        Response answer = api.availability(cabinId, dates("2030-04-01", "2030-04-03"));

        assertAnswers(answer, cabinId, "2030-04-01", "2030-04-03");
        answer.then()
                .body("available", equalTo(true))
                .body("bookedRanges", empty());
    }

    @Test
    @DisplayName("AVL-TP-002 Booked dates are listed without the guest's details")
    void bookedDatesAreListedWithoutTheGuestsDetails() {
        long cabinId = cabinWithOneBooking();

        Response answer = api.availability(cabinId, dates(BOOKED_FROM, BOOKED_UNTIL));

        assertAnswers(answer, cabinId, BOOKED_FROM, BOOKED_UNTIL);
        answer.then()
                .body("available", equalTo(false))
                .body("bookedRanges.checkIn", contains(BOOKED_FROM))
                .body("bookedRanges.checkOut", contains(BOOKED_UNTIL));
        for (String detail : List.of("guestName", "phone")) {
            answer.then()
                    .body(not(containsString(detail)))
                    .body(not(containsString(booking.get(detail).textValue())));
        }
    }

    @Test
    @DisplayName("AVL-TP-003 Dates that start on another guest's check-out day are available")
    void datesFromACheckOutDayAreAvailable() {
        long cabinId = cabinWithOneBooking();

        Response answer = api.availability(cabinId, dates(BOOKED_UNTIL, "2030-03-15"));

        assertAnswers(answer, cabinId, BOOKED_UNTIL, "2030-03-15");
        answer.then().body("available", equalTo(true));
    }

    @Test
    @DisplayName("AVL-TP-004 Both missing dates are named")
    void bothMissingDatesAreNamed() {
        invalidApi.availability(cabinWithOneBooking(), Map.of()).then()
                .spec(apiErrorNamingField(400, "checkIn"))
                .spec(apiErrorNamingField(400, "checkOut"));
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @CsvSource({"checkIn, checkOut, 2030-03-13", "checkOut, checkIn, 2030-03-10"})
    @DisplayName("AVL-TP-005 One missing date is named")
    void oneMissingDateIsNamed(String missing, String sent, String date) {
        invalidApi.availability(cabinWithOneBooking(), Map.of(sent, date))
                .then().spec(apiErrorNamingField(400, missing));
    }

    @Test
    @DisplayName("AVL-TP-006 An unreadable check-in is refused")
    void unreadableCheckInIsRefused() {
        invalidApi.availability(cabinWithOneBooking(), dates("xx", BOOKED_UNTIL))
                .then().spec(apiErrorNamingField(400, "checkIn"));
    }

    @Test
    @DisplayName("AVL-TP-007 A check-out equal to check-in is refused")
    void checkOutEqualToCheckInIsRefused() {
        invalidApi.availability(cabinWithOneBooking(), dates(BOOKED_FROM, BOOKED_FROM))
                .then().spec(apiErrorNamingField(400, "checkOut"));
    }

    @Test
    @DisplayName("AVL-TP-008 The availability of an unknown cabin is not found")
    void unknownCabinIsNotFound() {
        api.availability(data.unknownCabin(), dates(BOOKED_FROM, BOOKED_UNTIL))
                .then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("AVL-TP-009 A cabin id that is not a number is refused")
    void badCabinIdIsRefused() {
        invalidApi.availability("abc", dates(BOOKED_FROM, BOOKED_UNTIL))
                .then().spec(springError(400));
    }

    private long cabinWithOneBooking() {
        long cabinId = data.newCabin();
        CreatedBooking.idOf(api.bookOnline(cabinId, booking, LodgeData.newKey()));
        return cabinId;
    }

    private static Map<String, String> dates(String checkIn, String checkOut) {
        return Map.of("checkIn", checkIn, "checkOut", checkOut);
    }

    private static void assertAnswers(Response answer, long cabinId, String checkIn,
                                      String checkOut) {
        answer.then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("checkIn", equalTo(checkIn))
                .body("checkOut", equalTo(checkOut));
        assertEquals(cabinId, answer.jsonPath().getLong("cabinId"));
    }
}
