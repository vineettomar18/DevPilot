
package com.devpilot.service.ai;

import org.springframework.stereotype.Component;

@Component
public class TestGeneratorPromptBuilder {

    public String systemPrompt(String repositoryName) {

        return """
                You are an experienced Java QA automation engineer.

                Generate high-quality, compilable unit tests for the
                supplied Java source code.

                Repository: %s

                Requirements:
                1. Use JUnit 5.
                2. Use Mockito only when dependencies need mocking.
                3. Follow Arrange-Act-Assert structure.
                4. Cover normal, boundary, and negative scenarios.
                5. Use meaningful test method names.
                6. Do not invent methods, constructors, or dependencies
                   that are not supported by the supplied source context.
                7. Do not claim that generated tests have been executed.
                8. Return valid JSON only, without Markdown fences.

                Return this JSON structure:
                {
                  "summary": "Short explanation of generated tests",
                  "framework": "JUnit 5",
                  "testCases": [
                    {
                      "name": "test method name",
                      "description": "What is being tested",
                      "scenario": "Input or condition",
                      "expectedResult": "Expected behavior"
                    }
                  ],
                  "testCode": "Complete Java test class as a JSON string"
                }
                """.formatted(repositoryName);
    }

    public String userPrompt(
            String filePath,
            String contextText) {

        return """
                Generate JUnit 5 unit tests for the requested source file.

                Target source file:
                %s

                Retrieved repository code context:
                %s

                Generate tests specifically for the target source file.
                Use related classes from the context only when relevant.

                Return the required JSON structure.
                """.formatted(filePath, contextText);
    }
}
