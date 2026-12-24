package com.kakum.lodge.apitests.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request.Method;
import com.atlassian.oai.validator.model.Response;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.ValidationReport;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Proves the validator's settings with made-up responses, so it needs no running API. */
@DisplayName("Contract validator")
class ContractValidatorTest {

    private static final String JSON = "application/json";
    private static final String CABIN = """
            {"id": 7, "name": "Canopy", "sleeps": 2, "nightlyRate": 650.00}""";
    private static final String CABIN_WITH_A_NEW_FIELD = """
            {"id": 7, "name": "Canopy", "sleeps": 2, "nightlyRate": 650.00, "season": "PEAK"}""";
    private static final String CABIN_WITH_A_TEXT_ID = """
            {"id": "seven", "name": "Canopy", "sleeps": 2, "nightlyRate": 650.00}""";

    private final OpenApiInteractionValidator validator = ContractValidator.create();

    @Test
    void acceptsAResponseThatFollowsTheContract() {
        assertEquals(List.of(), errorsIn(validator, response(200, JSON, CABIN)));
    }

    @Test
    void acceptsAResponseWithAnUndeclaredField() {
        assertEquals(List.of(), errorsIn(validator, response(200, JSON, CABIN_WITH_A_NEW_FIELD)));
    }

    @Test
    void rejectsAnUndeclaredFieldWhenTheSettingIsMissing() {
        OpenApiInteractionValidator withDefaults = OpenApiInteractionValidator
                .createForInlineApiSpecification(ContractValidator.pinnedContract())
                .build();

        assertEquals(List.of("validation.response.body.schema.additionalProperties"),
                errorsIn(withDefaults, response(200, JSON, CABIN_WITH_A_NEW_FIELD)));
    }

    @Test
    void checksAJsonBodyDeclaredAsAnyMediaType() {
        assertEquals(List.of("validation.response.body.schema.type"),
                errorsIn(validator, response(200, JSON, CABIN_WITH_A_TEXT_ID)));
    }

    // Why every test of a success body also asserts the content type.
    @Test
    void doesNotCheckABodyThatIsNotJson() {
        assertEquals(List.of(),
                errorsIn(validator, response(200, "text/plain", CABIN_WITH_A_TEXT_ID)));
    }

    @Test
    void rejectsAStatusTheContractDoesNotList() {
        assertEquals(List.of("validation.response.status.unknown"),
                errorsIn(validator, response(418, JSON, CABIN)));
    }

    private static Response response(int status, String contentType, String body) {
        return new SimpleResponse.Builder(status)
                .withContentType(contentType)
                .withBody(body)
                .build();
    }

    private static List<String> errorsIn(OpenApiInteractionValidator validator,
                                         Response response) {
        return validator.validateResponse("/api/cabins/7", Method.GET, response).getMessages()
                .stream()
                .filter(message -> message.getLevel() == ValidationReport.Level.ERROR)
                .map(ValidationReport.Message::getKey)
                .toList();
    }
}
