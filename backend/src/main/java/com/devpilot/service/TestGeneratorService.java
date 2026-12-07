
package com.devpilot.service;

import java.util.List;
import java.util.UUID;

import com.devpilot.dto.TestGeneratorRequest;
import com.devpilot.dto.TestGeneratorResponse;
import com.devpilot.entity.IndexStatus;
import com.devpilot.entity.Repository;
import com.devpilot.exceptions.BadRequestException;
import com.devpilot.service.ai.CodeContextRetriever;
import com.devpilot.service.ai.RetrievedContext;
import com.devpilot.service.ai.TestGeneratorPromptBuilder;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class TestGeneratorService {

    private static final String NO_MATCHES =
            "(no matching code chunks found)";

    private final RepoService repoService;
    private final CodeContextRetriever codeContextRetriever;
    private final TestGeneratorPromptBuilder promptBuilder;
    private final ChatModel chatModel;
    private final JsonMapper jsonMapper;

    @Transactional(readOnly = true)
    public TestGeneratorResponse generate(
            UUID userId,
            TestGeneratorRequest request) {

        // 1. Verify repository ownership
        Repository repo = repoService.requireOwned(
                request.repositoryId(),
                userId
        );

        // 2. Check indexing status
        if (repo.getIndexStatus() != IndexStatus.READY) {
            throw new BadRequestException(
                    "Repository must be indexed before test generation"
            );
        }

        // 3. Retrieve relevant code through RAG
        RetrievedContext context = codeContextRetriever.retrieve(
                repo.getId(),
                "Generate JUnit 5 unit tests for the source file: "
                        + request.filePath()
                        + ". Analyze its methods, constructors, dependencies, "
                        + "normal cases, boundary cases and error scenarios."
        );

        if (context.contextText().isBlank()
                || context.contextText().equals(NO_MATCHES)) {
            throw new BadRequestException(
                    "No matching code context found for test generation"
            );
        }

        // 4. Prepare prompts
        String systemPrompt = promptBuilder.systemPrompt(
                repo.getFullName()
        );

        String userPrompt = promptBuilder.userPrompt(
                request.filePath(),
                context.contextText()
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
                    "Gemini returned an empty test generation response"
            );
        }

        // 6. Parse Gemini JSON response
        try {
            String json = aiResponse.trim();

            if (json.startsWith("```")) {
                json = json.replaceFirst("^```(?:json)?\\s*", "");
                json = json.replaceFirst("\\s*```$", "");
            }

            TestGeneratorResponse parsed = jsonMapper.readValue(
                    json,
                    TestGeneratorResponse.class
            );

            // Always use citations from actual RAG retrieval
            return new TestGeneratorResponse(
                    parsed.summary(),
                    parsed.framework(),
                    parsed.testCases() == null
                            ? List.of()
                            : parsed.testCases(),
                    parsed.testCode(),
                    context.citations()
            );

        } catch (JacksonException ex) {
            throw new IllegalStateException(
                    "Failed to parse Gemini test generation response",
                    ex
            );
        }
    }
}
