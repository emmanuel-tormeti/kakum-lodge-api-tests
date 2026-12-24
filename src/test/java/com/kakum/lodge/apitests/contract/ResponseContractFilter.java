package com.kakum.lodge.apitests.contract;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request.Method;
import com.atlassian.oai.validator.report.ValidationReport;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter.OpenApiValidationException;
import com.atlassian.oai.validator.restassured.RestAssuredResponse;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/**
 * For requests that break the contract on purpose: OpenApiValidationFilter would reject
 * the request itself, so only the answer is checked here.
 */
public final class ResponseContractFilter implements Filter {

    private final OpenApiInteractionValidator validator;

    public ResponseContractFilter(OpenApiInteractionValidator validator) {
        this.validator = validator;
    }

    @Override
    public Response filter(FilterableRequestSpecification request,
                           FilterableResponseSpecification expected, FilterContext context) {
        Response response = context.next(request, expected);
        ValidationReport report = validator.validateResponse(request.getDerivedPath(),
                Method.valueOf(request.getMethod()), RestAssuredResponse.of(response));
        if (report.hasErrors()) {
            throw new OpenApiValidationException(report);
        }
        return response;
    }
}
