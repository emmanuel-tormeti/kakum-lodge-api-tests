package com.kakum.lodge.apitests.onlinebooking;

import static com.kakum.lodge.apitests.client.LodgeApi.IDEMPOTENT_REPLAYED;
import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.ConcurrentRequests;
import com.kakum.lodge.apitests.support.CreatedBooking;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.List;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Online booking retries")
class BookingRetryTest {

    private final LodgeApi api = LodgeApi.forValidRequests();
    private final ObjectNode booking = RequestBodies.onlineBooking();
    private final String key = LodgeData.newKey();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("RTY-TP-001 A retry with the same key returns the original, not a second booking")
    void retryWithTheSameKeyReturnsTheOriginalAndCreatesNoSecondBooking() {
        long cabinId = data.newCabin();
        Response original = api.bookOnline(cabinId, booking, key);
        long id = CreatedBooking.idOf(original);

        Response retry = api.bookOnline(cabinId, booking, key);

        original.then().header(IDEMPOTENT_REPLAYED, nullValue());
        assertReplays(original, retry);
        assertEquals(List.of(id), data.bookingIdsIn(cabinId));
    }

    @Test
    @DisplayName("RTY-TP-002 A retry after the booking was deleted still creates nothing")
    void retryAfterTheBookingWasDeletedStillCreatesNothing() {
        long cabinId = data.newCabin();
        Response original = api.bookOnline(cabinId, booking, key);
        // The nights are free again, so only the key can stop a second booking.
        api.deleteBooking(CreatedBooking.idOf(original)).then().statusCode(204);

        Response retry = api.bookOnline(cabinId, booking, key);

        assertReplays(original, retry);
        assertEquals(List.of(), data.bookingIdsIn(cabinId));
    }

    @Test
    @DisplayName("RTY-TP-003 A retry after a front desk change returns the original answer")
    void retryAfterAFrontDeskChangeReturnsTheOriginalAnswer() {
        long cabinId = data.newCabin();
        Response original = api.bookOnline(cabinId, booking, key);
        long id = CreatedBooking.idOf(original);
        ObjectNode change = RequestBodies.frontDeskBooking(cabinId)
                .put("checkIn", "2030-03-20")
                .put("checkOut", "2030-03-22");
        api.changeBooking(id, change).then().statusCode(200);

        Response retry = api.bookOnline(cabinId, booking, key);

        assertReplays(original, retry);
        assertEquals(List.of(id), data.bookingIdsIn(cabinId));
        api.bookingsOf(cabinId).then()
                .body("checkIn", contains("2030-03-20"))
                .body("checkOut", contains("2030-03-22"));
    }

    @Test
    @DisplayName("RTY-TP-004 The same key with a different request is refused")
    void sameKeyWithADifferentRequestIsRefusedWith422() {
        long cabinId = data.newCabin();
        CreatedBooking.idOf(api.bookOnline(cabinId, booking, key));
        List<Object> before = api.bookingsOf(cabinId).jsonPath().getList("$");
        ObjectNode differentRequest = RequestBodies.onlineBooking().put("guestName", "Other Guest");

        Response refused = api.bookOnline(cabinId, differentRequest, key);

        refused.then().spec(apiErrorWithoutFields(422));
        assertEquals(1, before.size());
        assertEquals(before, api.bookingsOf(cabinId).jsonPath().getList("$"));
    }

    @Test
    @DisplayName("RTY-TP-005 Two copies of one request at the same moment create one booking")
    void simultaneousCopiesOfOneRequestCreateOneBooking() throws Exception {
        long cabinId = data.newCabin();

        List<Response> answers = ConcurrentRequests.sendBoth(
                () -> api.bookOnline(cabinId, booking, key),
                () -> api.bookOnline(cabinId, booking, key));

        long id = CreatedBooking.idOf(answers.getFirst());
        assertEquals(id, CreatedBooking.idOf(answers.getLast()));
        assertThat(answers.stream().map(answer -> answer.getHeader(IDEMPOTENT_REPLAYED)).toList(),
                containsInAnyOrder(nullValue(), equalTo("true")));
        assertEquals(List.of(id), data.bookingIdsIn(cabinId));
    }

    @Test
    @DisplayName("RTY-TP-006 The key of a request refused for an overlap can be used again")
    void keyOfARequestRefusedWith409CanBeUsedAgain() {
        long cabinId = data.newCabin();
        String refusedKey = LodgeData.newKey();
        long firstId = CreatedBooking.idOf(api.bookOnline(cabinId, booking, key));
        api.bookOnline(cabinId, RequestBodies.onlineBooking("2030-03-11", "2030-03-12"), refusedKey)
                .then().spec(apiErrorWithoutFields(409));

        Response accepted = api.bookOnline(cabinId,
                RequestBodies.onlineBooking("2030-03-13", "2030-03-15"), refusedKey);

        long secondId = CreatedBooking.idOf(accepted);
        accepted.then().header(IDEMPOTENT_REPLAYED, nullValue());
        assertThat(data.bookingIdsIn(cabinId), containsInAnyOrder(firstId, secondId));
    }

    private static void assertReplays(Response original, Response retry) {
        retry.then()
                .statusCode(201)
                .contentType(ContentType.JSON)
                .header(IDEMPOTENT_REPLAYED, "true");
        assertEquals(original.jsonPath().getMap("$"), retry.jsonPath().getMap("$"));
        assertEquals(LodgeApi.locationPath(original), LodgeApi.locationPath(retry));
    }
}
