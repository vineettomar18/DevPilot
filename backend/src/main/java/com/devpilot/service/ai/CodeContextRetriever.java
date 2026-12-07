
package com.devpilot.service.ai;

import java.util.UUID;
import java.util.stream.Collectors;

import com.devpilot.entity.Repository;
import com.devpilot.repository.RepositoryRepository;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CodeContextRetriever {

    private static final String NO_MATCHES =
            "(no matching code chunks found)";

    private final VectorStore vectorStore;
    private final CitationMapper citationMapper;
    private final RepositoryRepository repositoryRepository;

    public RetrievedContext retrieve(
            UUID repositoryId,
            String question) {

        // Get repository and its active index version
        Repository repository = repositoryRepository.findById(repositoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found"));

        String activeIndexVersion =
                repository.getActiveIndexVersion();

        FilterExpressionBuilder feb =
                new FilterExpressionBuilder();

        // Always restrict retrieval to the requested repository
        var repositoryFilter = feb.eq(
                RagSettings.METADATA_REPO_ID,
                repositoryId.toString()
        );

        var filter = activeIndexVersion == null
                || activeIndexVersion.isBlank()
                ? repositoryFilter.build()
                : feb.and(
                repositoryFilter,
                feb.eq(
                        RagSettings.METADATA_INDEX_VERSION,
                        activeIndexVersion
                )
        ).build();

        // Perform semantic search
        var search = SearchRequest.builder()
                .query(question)
                .topK(RagSettings.TOP_K_CHUNKS)
                .filterExpression(filter)
                .build();

        var documents = vectorStore.similaritySearch(search);

        // Map retrieved documents to citations
        var citations = documents.stream()
                .map(citationMapper::fromDocument)
                .distinct()
                .toList();

        // Combine retrieved code chunks
        var contextText = documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));

        if (contextText.isBlank()) {
            contextText = NO_MATCHES;
        }

        return new RetrievedContext(citations, contextText);
    }
}
