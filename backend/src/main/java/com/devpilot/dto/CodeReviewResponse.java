package com.devpilot.dto;

import java.util.List;

public record CodeReviewResponse(
        String summary,
        List<CodeReviewFinding> findings,
        List<CitationDto> citations
) {
    public record CodeReviewFinding(
            String severity,
            String title,
            String description,
            String filePath,
            Integer startLine,
            Integer endLine,
            String suggestion
    ) {}
}
