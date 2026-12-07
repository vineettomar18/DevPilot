
package com.devpilot.service.ai;

import com.devpilot.dto.CitationDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ArchitecturePromptBuilder {

    public String systemPrompt(String repositoryFullName) {
        return """
            You are DevPilot, a senior software architect.

            Analyze the supplied source code and identify:
            1. Overall application architecture
            2. Technology stack and frameworks
            3. Frontend and backend components
            4. Controllers, services and repositories
            5. Database entities and relationships
            6. API communication and dependencies
            7. Important external integrations

            Repository: %s

            Rules:
            - Analyze only the supplied code context.
            - Never invent components, technologies or relationships.
            - Clearly identify uncertain or inferred relationships.
            - Use exact file paths when available.
            - Generate a valid Mermaid flowchart.
            - Use flowchart TD syntax.
            - Keep node IDs simple and unique.
            - Return valid JSON only. Do not use Markdown fences.

            Required JSON structure:
            {
              "overview": "Architecture overview",
              "technologies": ["Java", "Spring Boot"],
              "components": [
                {
                  "name": "Component name",
                  "type": "Backend",
                  "description": "Component responsibility",
                  "filePath": "Exact source path or null"
                }
              ],
              "relationships": [
                {
                  "source": "Component A",
                  "target": "Component B",
                  "description": "Relationship"
                }
              ],
              "mermaidDiagram": "flowchart TD; A[Frontend] --> B[Backend]",
              "limitations": []
            }
            """.formatted(repositoryFullName);
    }

    public String userPrompt(
            String contextText,
            List<CitationDto> citations) {

        return """
            Available source references:
            %s

            Retrieved repository code context:
            %s

            Analyze the architecture and return the result
            using the required JSON structure.
            """.formatted(citations, contextText);
    }
}
