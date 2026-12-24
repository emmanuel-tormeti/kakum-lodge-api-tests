package com.kakum.lodge.apitests.client;

import static io.restassured.RestAssured.given;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import com.kakum.lodge.apitests.config.BaseUrl;
import com.kakum.lodge.apitests.contract.ContractValidator;
import com.kakum.lodge.apitests.contract.ResponseContractFilter;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.URI;
import java.util.Map;

/**
 * Ids and bodies are plain objects so that tests can also send values the API must refuse.
 */
public final class LodgeApi {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private static final String CABINS = "/api/cabins";
    private static final String CABIN = CABINS + "/{id}";
    private static final String CABIN_BOOKINGS = CABINS + "/{cabinId}/bookings";
    private static final String AVAILABILITY = CABINS + "/{cabinId}/availability";
    private static final String BOOKINGS = "/api/bookings";
    private static final String BOOKING = BOOKINGS + "/{id}";
    private static final String BOOKING_HISTORY = "/api/booking-history/{bookingId}";

    private static final OpenApiInteractionValidator CONTRACT = ContractValidator.create();

    private final Filter contractCheck;

    private LodgeApi(Filter contractCheck) {
        this.contractCheck = contractCheck;
    }

    public static LodgeApi forValidRequests() {
        return new LodgeApi(new OpenApiValidationFilter(CONTRACT));
    }

    public static LodgeApi forInvalidRequests() {
        return new LodgeApi(new ResponseContractFilter(CONTRACT));
    }

    public static LodgeApi withoutContractCheck() {
        return new LodgeApi((request, expected, context) -> context.next(request, expected));
    }

    public Response allCabins() {
        return request().get(CABINS);
    }

    public Response createCabin(Object body) {
        return requestWith(body).post(CABINS);
    }

    public Response getCabin(Object id) {
        return request().get(CABIN, id);
    }

    public Response changeCabin(Object id, Object body) {
        return requestWith(body).put(CABIN, id);
    }

    public Response deleteCabin(Object id) {
        return request().delete(CABIN, id);
    }

    public Response availability(Object cabinId, Map<String, String> dates) {
        return request().queryParams(dates).get(AVAILABILITY, cabinId);
    }

    public Response bookOnline(Object cabinId, Object body, String idempotencyKey) {
        return requestWith(body)
                .header(IDEMPOTENCY_KEY, idempotencyKey)
                .post(CABIN_BOOKINGS, cabinId);
    }

    public Response bookOnlineWithoutKey(Object cabinId, Object body) {
        return requestWith(body).post(CABIN_BOOKINGS, cabinId);
    }

    public Response bookAtFrontDesk(Object body) {
        return requestWith(body).post(BOOKINGS);
    }

    public Response allBookings() {
        return request().get(BOOKINGS);
    }

    public Response bookingsOf(Object cabinId) {
        return request().queryParam("cabinId", cabinId).get(BOOKINGS);
    }

    public Response getBooking(Object id) {
        return request().get(BOOKING, id);
    }

    public Response changeBooking(Object id, Object body) {
        return requestWith(body).put(BOOKING, id);
    }

    public Response deleteBooking(Object id) {
        return request().delete(BOOKING, id);
    }

    public Response historyOf(Object bookingId) {
        return request().get(BOOKING_HISTORY, bookingId);
    }

    public Response getCreated(Response created) {
        return request().get(locationPath(created));
    }

    // Behind a proxy the API reports the wrong scheme or host, so only the path is compared.
    public static String locationPath(Response created) {
        return URI.create(created.getHeader("Location")).getPath();
    }

    private RequestSpecification request() {
        return given()
                .baseUri(BaseUrl.resolve())
                .filter(new AllureRestAssured())
                .filter(contractCheck);
    }

    private RequestSpecification requestWith(Object body) {
        return request().contentType(ContentType.JSON).body(body.toString());
    }
}
