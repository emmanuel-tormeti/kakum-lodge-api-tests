package com.kakum.lodge.apitests.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kakum.lodge.apitests.config.ClasspathFile;
import com.kakum.lodge.apitests.config.ConfigFile;
import java.io.UncheckedIOException;

public final class RequestBodies {

    private static final String DIRECTORY_KEY = "testdata.directory";
    private static final ObjectMapper JSON = new ObjectMapper();

    private RequestBodies() {
    }

    public static ObjectNode cabin() {
        return read("cabin.json");
    }

    public static ObjectNode frontDeskBooking(long cabinId) {
        return read("front-desk-booking.json").put("cabinId", cabinId);
    }

    public static ObjectNode onlineBooking() {
        return read("online-booking.json");
    }

    public static ObjectNode onlineBooking(String checkIn, String checkOut) {
        return onlineBooking().put("checkIn", checkIn).put("checkOut", checkOut);
    }

    private static ObjectNode read(String fileName) {
        String path = ConfigFile.load().required(DIRECTORY_KEY) + "/" + fileName;
        try {
            return JSON.readValue(ClasspathFile.read(path), ObjectNode.class);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(path + " is not a JSON object", e);
        }
    }
}
