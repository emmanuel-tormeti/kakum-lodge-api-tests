package com.kakum.lodge.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.kakum.lodge.apitests.client.LodgeApi;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

public final class CreatedBooking {

    private CreatedBooking() {
    }

    /** Fails unless the answer is a 201 whose Location leads to the new booking. */
    public static long idOf(Response created) {
        created.then().statusCode(201).contentType(ContentType.JSON);
        long id = created.jsonPath().getLong("id");
        assertEquals("/api/bookings/" + id, LodgeApi.locationPath(created));

        Response fetched = LodgeApi.forValidRequests().getCreated(created);
        fetched.then().statusCode(200).contentType(ContentType.JSON);
        assertEquals(id, fetched.jsonPath().getLong("id"));
        return id;
    }
}
