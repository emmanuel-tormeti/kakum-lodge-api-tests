package com.kakum.lodge.apitests.contract;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolverFactory;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Checks requests and responses against the pinned copy of the API contract.
 *
 * <p>The contract declares success bodies as any media type and lists no required response
 * fields, so tests must also assert the content type and the values the API promises.
 */
public final class ContractValidator {

    private static final String PINNED_CONTRACT = "/openapi.json";

    private ContractValidator() {
    }

    /** A validator that accepts response fields the contract does not declare yet. */
    public static OpenApiInteractionValidator create() {
        // By default an undeclared field is an error, so a new pricing field would fail the suite.
        return OpenApiInteractionValidator.createForInlineApiSpecification(pinnedContract())
                .withLevelResolver(LevelResolverFactory.withAdditionalPropertiesIgnored())
                .build();
    }

    static String pinnedContract() {
        try (InputStream contract =
                ContractValidator.class.getResourceAsStream(PINNED_CONTRACT)) {
            if (contract == null) {
                throw new FileNotFoundException(PINNED_CONTRACT + " is not on the classpath");
            }
            return new String(contract.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the pinned API contract", e);
        }
    }
}
