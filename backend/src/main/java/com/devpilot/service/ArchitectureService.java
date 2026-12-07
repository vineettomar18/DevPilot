
package com.devpilot.service;

import com.devpilot.dto.ArchitectureRequest;
import com.devpilot.dto.ArchitectureResponse;
import com.devpilot.entity.IndexStatus;
import com.devpilot.entity.Repository;
import com.devpilot.exceptions.BadRequestException;
import com.devpilot.service.ai.ArchitecturePromptBuilder;
import com.devpilot.service.ai.CodeContextRetriever;
import com.devpilot.service.ai.RetrievedContext;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ArchitectureService {

    private final RepoService repoService;
    private final CodeContextRetriever codeContextRetriever;
    private final ArchitecturePromptBuilder promptBuilder;
    private final ChatModel chatModel;
    private final JsonMapper jsonMapper;

    @Transactional(readOnly = true)
    public ArchitectureResponse generate(
            UUID userId,
            ArchitectureRequest request) {

        // 1. Verify repository ownership
        Repository repo = repoService.requireOwned(
                request.repositoryId(), userId
        );


// 2. Check whether a usable index exists
        String activeIndexVersion = repo.getActiveIndexVersion();

        boolean hasActiveIndex = activeIndexVersion != null
                && !activeIndexVersion.isBlank();

        boolean hasLegacyReadyIndex =
                repo.getIndexStatus() == IndexStatus.READY
                        && !hasActiveIndex;

        if (!hasActiveIndex && !hasLegacyReadyIndex) {
            throw new BadRequestException(
                    "Repository must have a completed index before architecture generation"
            );
        }


        // 3. Retrieve repository code context
        RetrievedContext context = codeContextRetriever.retrieve(
                repo.getId(),
                "Analyze the overall software architecture, project structure, "
                        + "frontend, backend, APIs, database, services, "
                        + "dependencies and component relationships"
        );

        if (context.contextText().isBlank()
                || context.contextText().equals("(no matching code chunks found)")) {
            throw new BadRequestException(
                    "No matching code context found for architecture generation"
            );
        }

        // 4. Prepare prompts
        String systemPrompt = promptBuilder.systemPrompt(
                repo.getFullName()
        );

        String userPrompt = promptBuilder.userPrompt(
                context.contextText(),
                context.citations()
        );

        // 5. Call Gemini
        String aiResponse = ChatClient.builder(chatModel)
                .build()
                .prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();

        if (aiResponse == null || aiResponse.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty architecture response"
            );
        }

        // 6. Parse Gemini JSON response
        try {
            String json = aiResponse.trim();

            if (json.startsWith("```")) {
                json = json.replaceFirst("^```(?:json)?\\s*", "");
                json = json.replaceFirst("\\s*```$", "");
            }

            ArchitectureResponse parsed = jsonMapper.readValue(
                    json,
                    ArchitectureResponse.class
            );

            // Always use citations from actual RAG retrieval
            return new ArchitectureResponse(
                    parsed.overview(),
                    parsed.technologies() == null
                            ? List.of() : parsed.technologies(),
                    parsed.components() == null
                            ? List.of() : parsed.components(),
                    parsed.relationships() == null
                            ? List.of() : parsed.relationships(),
                    parsed.mermaidDiagram(),
                    parsed.limitations() == null
                            ? List.of() : parsed.limitations(),
                    context.citations()
            );

        } catch (JacksonException ex) {
            throw new IllegalStateException(
                    "Failed to parse Gemini architecture response",
                    ex
            );
        }
    }
}
