package com.kakum.lodge.apitests;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.notNullValue;

import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import com.kakum.lodge.apitests.config.BaseUrl;
import com.kakum.lodge.apitests.contract.ContractValidator;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Smoke test")
class SmokeTest {

    @Test
    @DisplayName("CAB-TP-001 The API lists its cabins as the contract says")
    void listsTheCabins() {
        given()
                .baseUri(BaseUrl.resolve())
                .filter(new AllureRestAssured())
                .filter(new OpenApiValidationFilter(ContractValidator.create()))
        .when()
                .get("/api/cabins")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", everyItem(notNullValue()))
                .body("name", everyItem(notNullValue()));
    }
}
