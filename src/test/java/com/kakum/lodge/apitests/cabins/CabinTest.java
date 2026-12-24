package com.kakum.lodge.apitests.cabins;

import static com.kakum.lodge.apitests.support.ErrorBodies.apiErrorWithoutFields;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.client.LodgeApi;
import com.kakum.lodge.apitests.support.LodgeData;
import com.kakum.lodge.apitests.support.RequestBodies;
import com.kakum.lodge.apitests.support.SentValues;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Cabins")
class CabinTest {

    private final LodgeApi api = LodgeApi.forValidRequests();

    @AutoClose
    private final LodgeData data = new LodgeData();

    @Test
    @DisplayName("CAB-TP-002 The list of cabins contains a new cabin")
    void listContainsANewCabin() {
        long id = data.newCabin();

        Response cabins = api.allCabins();

        cabins.then().statusCode(200).contentType(ContentType.JSON);
        assertThat(cabins.jsonPath().getList("id", Long.class), hasItem(id));
    }

    @Test
    @DisplayName("CAB-TP-003 A valid cabin is created")
    void validCabinIsCreated() {
        assertIsCreated(RequestBodies.cabin());
    }

    @Test
    @DisplayName("CAB-TP-004 A cabin can be free of charge")
    void cabinCanBeFreeOfCharge() {
        assertIsCreated(RequestBodies.cabin().put("nightlyRate", 0));
    }

    @Test
    @DisplayName("CAB-TP-010 A cabin can be read")
    void cabinCanBeRead() {
        long id = data.newCabin();

        assertIsTheCabin(id, RequestBodies.cabin(), api.getCabin(id));
    }

    @Test
    @DisplayName("CAB-TP-013 New cabin details are stored")
    void newDetailsAreStored() {
        long id = data.newCabin();
        ObjectNode change = RequestBodies.cabin()
                .put("name", "QA cabin renamed")
                .put("sleeps", 4)
                .put("nightlyRate", 150.50);

        Response changed = api.changeCabin(id, change);

        assertIsTheCabin(id, change, changed);
        assertIsTheCabin(id, change, api.getCabin(id));
    }

    @Test
    @DisplayName("CAB-TP-018 A deleted cabin is gone")
    void deletedCabinIsGone() {
        // Not made through LodgeData, whose cleanup would fail on a cabin that is already gone.
        long id = api.createCabin(RequestBodies.cabin()).jsonPath().getLong("id");

        api.deleteCabin(id).then().statusCode(204).body(emptyString());

        api.getCabin(id).then().spec(apiErrorWithoutFields(404));
    }

    private void assertIsCreated(ObjectNode cabin) {
        Response created = data.removeLater(api.createCabin(cabin));

        created.then().statusCode(201);
        SentValues.assertReturned(cabin, created);
        long id = created.jsonPath().getLong("id");
        assertEquals("/api/cabins/" + id, LodgeApi.locationPath(created));
        assertIsTheCabin(id, cabin, api.getCreated(created));
    }

    private static void assertIsTheCabin(long id, ObjectNode expected, Response response) {
        response.then().statusCode(200);
        assertEquals(id, response.jsonPath().getLong("id"));
        SentValues.assertReturned(expected, response);
    }
}
