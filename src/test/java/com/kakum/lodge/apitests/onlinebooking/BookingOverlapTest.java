package com.kakum.lodge.apitests.onlinebooking;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.ConcurrentRequests;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.response.Response;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Online booking overlaps")
class BookingOverlapTest {

    private static final String CHECK_IN = "2030-03-10";
    private static final String CHECK_OUT = "2030-03-13";

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @ParameterizedTest(name = "{displayName}: {0}")
    @CsvSource({
            "same dates,     2030-03-10, 2030-03-13",
            "inside,         2030-03-11, 2030-03-12",
            "around,         2030-03-09, 2030-03-14",
            "over the start, 2030-03-09, 2030-03-11",
            "over the end,   2030-03-12, 2030-03-15"
    })
    @DisplayName("OVL-TP-001 Dates that overlap an online booking are refused, nothing is stored")
    void overlappingDatesAreRefusedWith409AndNothingIsStored(String overlap, String checkIn,
                                                             String checkOut) {
        long cabinId = data.newCabin();
        long firstId = CreatedBooking.idOf(book(cabinId, CHECK_IN, CHECK_OUT));

        Response refused = book(cabinId, checkIn, checkOut);

        refused.then().spec(apiErrorWithoutFields(409));
        assertEquals(List.of(firstId), data.bookingIdsIn(cabinId));
    }

    @Test
    @DisplayName("OVL-TP-002 An online booking over a front desk booking is refused")
    void onlineBookingOverAFrontDeskBookingIsRefusedWith409() {
        long cabinId = data.newCabin();
        long firstId = CreatedBooking.idOf(
                api.bookAtFrontDesk(RequestBodies.frontDeskBooking(cabinId)
                        .put("checkIn", CHECK_IN)
                        .put("checkOut", CHECK_OUT)));

        Response refused = book(cabinId, CHECK_IN, CHECK_OUT);

        refused.then().spec(apiErrorWithoutFields(409));
        assertEquals(List.of(firstId), data.bookingIdsIn(cabinId));
    }

    @Test
    @DisplayName("OVL-TP-003 Checking in on another guest's check-out day is allowed")
    void checkInOnAnotherGuestsCheckOutDayIsAllowed() {
        assertBothAreBooked(CHECK_OUT, "2030-03-15");
    }

    @Test
    @DisplayName("OVL-TP-004 Checking out on another guest's check-in day is allowed")
    void checkOutOnAnotherGuestsCheckInDayIsAllowed() {
        assertBothAreBooked("2030-03-08", CHECK_IN);
    }

    @Test
    @DisplayName("OVL-TP-005 Of two overlapping requests at the same moment only one is booked")
    void simultaneousOverlappingRequestsLetOnlyOneThrough() throws Exception {
        long cabinId = data.newCabin();

        List<Response> byStatus = ConcurrentRequests.sendBoth(
                        () -> book(cabinId, CHECK_IN, CHECK_OUT),
                        () -> book(cabinId, CHECK_IN, CHECK_OUT))
                .stream()
                .sorted(Comparator.comparingInt(Response::statusCode))
                .toList();

        long bookedId = CreatedBooking.idOf(byStatus.getFirst());
        byStatus.getLast().then().spec(apiErrorWithoutFields(409));
        assertEquals(List.of(bookedId), data.bookingIdsIn(cabinId));
    }

    private void assertBothAreBooked(String checkIn, String checkOut) {
        long cabinId = data.newCabin();
        long firstId = CreatedBooking.idOf(book(cabinId, CHECK_IN, CHECK_OUT));
        long secondId = CreatedBooking.idOf(book(cabinId, checkIn, checkOut));

        assertThat(data.bookingIdsIn(cabinId), containsInAnyOrder(firstId, secondId));
    }

    private Response book(long cabinId, String checkIn, String checkOut) {
        return api.bookOnline(cabinId, RequestBodies.onlineBooking(checkIn, checkOut),
                LodgeData.newKey());
    }
}
