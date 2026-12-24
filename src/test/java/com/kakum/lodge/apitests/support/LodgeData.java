package com.kakum.lodge.apitests.support;

import static org.junit.jupiter.api.Assertions.assertAll;

import com.kakum.lodge.apitests.client.LodgeApi;
import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Creates cabins for one test and removes them, with every booking in them, when closed.
 */
public final class LodgeData implements AutoCloseable {

    private final LodgeApi api = LodgeApi.forValidRequests();
    private final List<Long> cabinIds = new ArrayList<>();

    public static String newKey() {
        return UUID.randomUUID().toString();
    }

    public long newCabin() {
        long id = createCabin();
        cabinIds.add(id);
        return id;
    }

    /** Also takes a refused request, in case the API stores a cabin it should have refused. */
    public Response removeLater(Response cabinAnswer) {
        if (cabinAnswer.statusCode() == 201) {
            cabinIds.add(cabinAnswer.jsonPath().getLong("id"));
        }
        return cabinAnswer;
    }

    public long unknownCabin() {
        long id = createCabin();
        deleteCabin(id);
        return id;
    }

    public long unknownBooking() {
        Response created = api.bookAtFrontDesk(RequestBodies.frontDeskBooking(newCabin()));
        long id = CreatedBooking.idOf(created);
        api.deleteBooking(id).then().statusCode(204);
        return id;
    }

    public List<Long> bookingIdsIn(long cabinId) {
        return api.bookingsOf(cabinId).then()
                .statusCode(200)
                .extract().jsonPath().getList("id", Long.class);
    }

    // assertAll goes on after a failure, so one stuck cabin does not leave the others behind.
    @Override
    public void close() {
        assertAll("Test data is removed",
                cabinIds.stream().map(id -> () -> deleteCabinWithBookings(id)));
    }

    private long createCabin() {
        return api.createCabin(RequestBodies.cabin()).then()
                .statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    private void deleteCabinWithBookings(long cabinId) {
        bookingIdsIn(cabinId).forEach(id -> api.deleteBooking(id).then().statusCode(204));
        deleteCabin(cabinId);
    }

    private void deleteCabin(long id) {
        api.deleteCabin(id).then().statusCode(204);
    }
}
