package com.kakum.lodge.apitests.support;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

public final class SentValues {

    private SentValues() {
    }

    public static void assertReturned(ObjectNode sent, Response response) {
        response.then().contentType(ContentType.JSON);
        JsonPath returned = response.jsonPath();
        assertAll(sent.properties().stream()
                .map(field -> () -> assertSame(field.getKey(), field.getValue(), returned)));
    }

    // 100 and 100.00 are the same number in JSON, so numbers are not compared as text.
    private static void assertSame(String name, JsonNode sent, JsonPath returned) {
        if (sent.isNumber()) {
            assertEquals(sent.doubleValue(), returned.getDouble(name), name);
        } else {
            assertEquals(sent.textValue(), returned.getString(name), name);
        }
    }
}
