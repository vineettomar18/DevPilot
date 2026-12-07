
package com.devpilot.dto;

import java.util.List;

public record TestGeneratorResponse(

        String summary,

        String framework,

        List<GeneratedTestCase> testCases,

        String testCode,

        List<CitationDto> citations

) {

    public record GeneratedTestCase(

            String name,

            String description,

            String scenario,

            String expectedResult

    ) {
    }
}
