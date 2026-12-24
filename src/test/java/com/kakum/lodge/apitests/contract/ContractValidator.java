package com.kakum.lodge.apitests.contract;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolverFactory;
import com.kakum.lodge.apitests.config.ConfigFile;
import com.kakum.lodge.apitests.support.ClasspathFile;

/**
 * Checks requests and responses against the pinned copy of the API contract.
 *
 * <p>The contract declares success bodies as any media type and lists no required response
 * fields, so tests must also assert the content type and the values the API promises.
 */
public final class ContractValidator {

    private static final String FILE_KEY = "contract.file";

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
        return ClasspathFile.read(ConfigFile.load().required(FILE_KEY));
    }
}
