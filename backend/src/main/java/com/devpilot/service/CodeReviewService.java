package com.devpilot.service;

import com.devpilot.dto.CodeReviewRequest;
import com.devpilot.dto.CodeReviewResponse;
import com.devpilot.entity.IndexStatus;
import com.devpilot.entity.Repository;
import com.devpilot.exceptions.BadRequestException;
import com.devpilot.service.ai.CodeContextRetriever;
import com.devpilot.service.ai.CodeReviewPromptBuilder;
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
public class CodeReviewService {

    private final RepoService repoService;
    private final CodeContextRetriever codeContextRetriever;
    private final CodeReviewPromptBuilder promptBuilder;
    private final ChatModel chatModel;
    private final JsonMapper jsonMapper;

    @Transactional(readOnly = true)
    public CodeReviewResponse review(UUID userId, CodeReviewRequest request) {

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
                    "Repository must have a completed index before code review"
            );
        }


        // 3. Retrieve relevant code using existing RAG
        RetrievedContext context = codeContextRetriever.retrieve(
                repo.getId(),
                "Review this repository for bugs, security vulnerabilities, " +
                        "performance problems, and code quality issues"
        );

        if (context.contextText().isBlank()
                || context.contextText().equals("(no matching code chunks found)")) {
            return new CodeReviewResponse(
                    "No matching code context was found for review.",
                    List.of(),
                    context.citations()
            );
        }

        // 4. Prepare review prompts
        String reviewType = request.reviewType() == null
                || request.reviewType().isBlank()
                ? "GENERAL"
                : request.reviewType();

        String systemPrompt = promptBuilder.systemPrompt(
                repo.getFullName()
        );

        String userPrompt = promptBuilder.userPrompt(
                context.contextText(),
                context.citations(),
                reviewType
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
                    "Gemini returned an empty code review response"
            );
        }

        // 6. Parse Gemini JSON response
        try {
            String json = aiResponse.trim();

            // Remove Markdown JSON fences if Gemini includes them
            if (json.startsWith("```")) {
                json = json.replaceFirst("^```(?:json)?\\s*", "");
                json = json.replaceFirst("\\s*```$", "");
            }

            CodeReviewResponse parsed = jsonMapper.readValue(
                    json,
                    CodeReviewResponse.class
            );

            // Always use citations from our actual RAG retrieval
            return new CodeReviewResponse(
                    parsed.summary(),
                    parsed.findings() == null
                            ? List.of()
                            : parsed.findings(),
                    context.citations()
            );

        } catch (JacksonException ex) {
            throw new IllegalStateException(
                    "Failed to parse Gemini code review response",
                    ex
            );
        }
    }
}
