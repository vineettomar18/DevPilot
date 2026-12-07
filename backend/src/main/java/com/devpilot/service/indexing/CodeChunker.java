

package com.devpilot.service.indexing;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.devpilot.service.ai.RagSettings;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CodeChunker {

    private final TokenTextSplitter splitter;
    private final CodeFileFilter fileFilter;

    public CodeChunker(
            @Value("${app.indexing.chunk-size:800}") int chunkSize,
            CodeFileFilter fileFilter) {

        int chunkTokens = Math.max(50, chunkSize / 4);

        this.splitter = TokenTextSplitter.builder()
                .withChunkSize(chunkTokens)
                .build();

        this.fileFilter = fileFilter;
    }

    // Backward-compatible method
    public List<Document> chunkFile(
            String repoId,
            String filePath,
            String content) {

        return chunkFile(repoId, filePath, content, null);
    }

    // Version-aware chunking method
    public List<Document> chunkFile(
            String repoId,
            String filePath,
            String content,
            String indexVersion) {

        if (content == null || content.isBlank()) {
            return List.of();
        }

        String language = fileFilter.detectLanguage(filePath);
        String[] lines = content.split("\\R", -1);

        Document source = new Document(
                content,
                baseMetadata(repoId, filePath, language)
        );

        List<Document> split = splitter.apply(List.of(source));

        return IntStream.range(0, split.size())
                .mapToObj(i -> {

                    Document chunk = split.get(i);

                    Map<String, Object> metadata =
                            new HashMap<>(chunk.getMetadata());

                    String chunkText = chunk.getText();

                    int startLine = findLineNumber(lines, chunkText, 0);

                    int endLine = startLine > 0
                            ? Math.min(
                            lines.length,
                            startLine + chunkText.split("\\R", -1).length - 1
                    )
                            : 0;

                    metadata.put(RagSettings.METADATA_REPO_ID, repoId);
                    metadata.put("filePath", filePath);
                    metadata.put("language", language);
                    metadata.put("chunkIndex", i);
                    metadata.put("startLine", startLine > 0 ? startLine : null);
                    metadata.put("endLine", endLine > 0 ? endLine : null);

                    if (indexVersion != null && !indexVersion.isBlank()) {
                        metadata.put(
                                RagSettings.METADATA_INDEX_VERSION,
                                indexVersion
                        );
                    }

                    return new Document(chunkText, metadata);
                })
                .toList();
    }

    private static int findLineNumber(
            String[] lines,
            String chunkText,
            int fromIndex) {

        String[] chunkLines = chunkText.split("\\R", -1);

        for (int i = fromIndex; i < lines.length; i++) {
            if (lines[i].equals(chunkLines[0])) {
                return i + 1;
            }
        }

        return -1;
    }

    private static Map<String, Object> baseMetadata(
            String repoId,
            String filePath,
            String language) {

        Map<String, Object> metadata = new HashMap<>();

        metadata.put(RagSettings.METADATA_REPO_ID, repoId);
        metadata.put("filePath", filePath);
        metadata.put("language", language);

        return metadata;
    }
}
