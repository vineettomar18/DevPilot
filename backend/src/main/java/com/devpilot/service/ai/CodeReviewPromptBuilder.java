package com.devpilot.service.ai;

import com.devpilot.dto.CitationDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CodeReviewPromptBuilder {

    public String systemPrompt(String repositoryFullName) {
        return """
            You are DevPilot, an expert senior software engineer
            performing a thorough code review.

            Review the supplied code for:
            1. Bugs and logical errors
            2. Security vulnerabilities
            3. Performance problems
            4. Code quality and maintainability issues
            5. Error handling problems

            Repository: %s

            Rules:
            - Analyze only the supplied code context.
            - Do not invent files, code, or line numbers.
            - Report only meaningful and actionable findings.
            - If the context is insufficient, mention this limitation.
            - Use severity values: CRITICAL, HIGH, MEDIUM, LOW.
            - Return valid JSON only. Do not use Markdown fences.

            Required JSON structure:
            {
              "summary": "Overall review summary",
              "findings": [
                {
                  "severity": "HIGH",
                  "title": "Finding title",
                  "description": "Explain the issue",
                  "filePath": "Exact source file path or null",
                  "startLine": null,
                  "endLine": null,
                  "suggestion": "Recommended fix"
                }
              ]
            }
            """.formatted(repositoryFullName);
    }

    public String userPrompt(
            String contextText,
            List<CitationDto> citations,
            String reviewType) {

        return """
            Review type: %s

            Available source references:
            %s

            Retrieved code context:
            %s

            Return the code review in the required JSON structure.
            """.formatted(reviewType, citations, contextText);
    }
}