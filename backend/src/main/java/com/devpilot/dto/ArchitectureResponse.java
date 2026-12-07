
package com.devpilot.dto;

import java.util.List;

public record ArchitectureResponse(
        String overview,
        List<String> technologies,
        List<ArchitectureComponent> components,
        List<ArchitectureRelationship> relationships,
        String mermaidDiagram,
        List<String> limitations,
        List<CitationDto> citations
) {

    public record ArchitectureComponent(
            String name,
            String type,
            String description,
            String filePath
    ) {}

    public record ArchitectureRelationship(
            String source,
            String target,
            String description
    ) {}
}
