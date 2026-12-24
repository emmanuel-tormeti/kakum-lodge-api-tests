package com.kakum.lodge.apitests.cabins;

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

@DisplayName("Cabin errors")
class CabinErrorTest {

    private static final String BAD_ID = "abc";
    private static final String MALFORMED_JSON = "{";

    private final LodgeApi api = LodgeApi.forInvalidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("CAB-TP-005 A cabin without a name is refused")
    void cabinWithoutANameIsRefused() {
        create(cabinWithout("name")).then().spec(apiErrorNamingField(400, "name"));
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @ValueSource(strings = {"", " "})
    @DisplayName("CAB-TP-005 A cabin with a blank name is refused")
    void cabinWithABlankNameIsRefused(String name) {
        create(RequestBodies.cabin().put("name", name))
                .then().spec(apiErrorNamingField(400, "name"));
    }

    @Test
    @DisplayName("CAB-TP-006 A cabin that sleeps nobody is refused")
    void cabinThatSleepsNobodyIsRefused() {
        create(RequestBodies.cabin().put("sleeps", 0))
                .then().spec(apiErrorNamingField(400, "sleeps"));
    }

    @Test
    @DisplayName("CAB-TP-007 A cabin without a number of sleeping places is refused")
    void cabinWithoutSleepsIsRefused() {
        create(cabinWithout("sleeps")).then().spec(springError(400));
    }

    @Test
    @DisplayName("CAB-TP-008 A cabin without a nightly rate is refused")
    void cabinWithoutANightlyRateIsRefused() {
        create(cabinWithout("nightlyRate")).then().spec(apiErrorNamingField(400, "nightlyRate"));
    }

    @Test
    @DisplayName("CAB-TP-008 A cabin with a nightly rate of -1 is refused")
    void cabinWithANegativeNightlyRateIsRefused() {
        create(RequestBodies.cabin().put("nightlyRate", -1))
                .then().spec(apiErrorNamingField(400, "nightlyRate"));
    }

    @Test
    @DisplayName("CAB-TP-009 A cabin in malformed JSON is refused")
    void cabinInMalformedJsonIsRefused() {
        create(MALFORMED_JSON).then().spec(springError(400));
    }

    @Test
    @DisplayName("CAB-TP-011 An unknown cabin is not found")
    void unknownCabinIsNotFound() {
        api.getCabin(data.unknownCabin()).then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("CAB-TP-012 Reading a cabin id that is not a number is refused")
    void readingABadIdIsRefused() {
        api.getCabin(BAD_ID).then().spec(springError(400));
    }

    @Test
    @DisplayName("CAB-TP-014 A change to an empty name is refused")
    void changeToAnEmptyNameIsRefused() {
        api.changeCabin(data.newCabin(), RequestBodies.cabin().put("name", ""))
                .then().spec(apiErrorNamingField(400, "name"));
    }

    @Test
    @DisplayName("CAB-TP-015 A change in malformed JSON is refused")
    void changeInMalformedJsonIsRefused() {
        api.changeCabin(data.newCabin(), MALFORMED_JSON).then().spec(springError(400));
    }

    @Test
    @DisplayName("CAB-TP-016 Changing a cabin id that is not a number is refused")
    void changingABadIdIsRefused() {
        api.changeCabin(BAD_ID, RequestBodies.cabin()).then().spec(springError(400));
    }

    @Test
    @DisplayName("CAB-TP-017 Changing an unknown cabin is refused")
    void changingAnUnknownCabinIsRefused() {
        api.changeCabin(data.unknownCabin(), RequestBodies.cabin())
                .then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("CAB-TP-019 Deleting an unknown cabin is refused")
    void deletingAnUnknownCabinIsRefused() {
        api.deleteCabin(data.unknownCabin()).then().spec(apiErrorWithoutFields(404));
    }

    @Test
    @DisplayName("CAB-TP-020 Deleting a cabin id that is not a number is refused")
    void deletingABadIdIsRefused() {
        api.deleteCabin(BAD_ID).then().spec(springError(400));
    }

    private Response create(Object cabin) {
        return data.removeLater(api.createCabin(cabin));
    }

    private static ObjectNode cabinWithout(String field) {
        ObjectNode cabin = RequestBodies.cabin();
        cabin.remove(field);
        return cabin;
    }
}
