
package com.devpilot.service.indexing;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.devpilot.entity.IndexStatus;
import com.devpilot.entity.Repository;
import com.devpilot.exceptions.BadRequestException;
import com.devpilot.exceptions.NotFoundException;
import com.devpilot.repository.RepositoryRepository;
import com.devpilot.service.UserService;
import com.devpilot.service.ai.RagSettings;
import com.devpilot.service.github.GitHubRateLimiter;
import com.devpilot.service.github.GithubApiClient;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class IndexingService {

    private static final int PROGRESS_EVERY_N_FILES = 5;

    private final RepositoryRepository repositoryRepository;
    private final UserService userService;
    private final GithubApiClient gitHubApiClient;
    private final CodeFileFilter fileFilter;
    private final CodeChunker codeChunker;
    private final GitHubRateLimiter rateLimiter;
    private final VectorStore vectorStore;
    private final IndexedFileService indexedFileService;

    @Value("${app.indexing.max-file-bytes:102400}")
    private long maxFileBytes;

    public Repository startIndexing(UUID repoId, UUID userId) {

        Repository repo = repositoryRepository
                .findByIdAndUserId(repoId, userId)
                .orElseThrow(() ->
                        new NotFoundException("Repository not found"));

        if (repo.getIndexStatus() == IndexStatus.INDEXING) {
            throw new BadRequestException(
                    "Repository is already being indexed"
            );
        }

        repo.setIndexStatus(IndexStatus.INDEXING);
        repo.setFilesProcessed(0);
        repo.setFilesTotal(0);
        repo.setErrorMessage(null);
        repo.setUpdatedAt(Instant.now());

        // Keep the previous active version until a new
        // generation has been indexed successfully.

        return repositoryRepository.save(repo);
    }

    @Async("indexingExecutor")
    public void indexAsync(UUID repoId, UUID userId) {

        try {
            doIndex(repoId, userId);

        } catch (Exception ex) {

            log.error("Indexing failed for repository {}", repoId, ex);

            markFailed(repoId, ex.getMessage());
        }
    }

    private void doIndex(UUID repoId, UUID userId) {

        String newVersion = UUID.randomUUID().toString();
        boolean activated = false;

        try {

            Repository repo = repositoryRepository.findById(repoId)
                    .orElseThrow(() ->
                            new NotFoundException("Repository not found"));

            String token = userService.decryptAccessToken(
                    userService.requiredById(userId)
            );

            String previousVersion = repo.getActiveIndexVersion();

            // 1. Fetch GitHub repository tree.
            Map<String, Object> tree = gitHubApiClient.getRepoTree(
                    token,
                    repo.getOwner(),
                    repo.getName(),
                    repo.getDefaultBranch()
            );

            // Never activate an incomplete repository tree.
            if (Boolean.TRUE.equals(tree.get("truncated"))) {
                throw new IllegalStateException(
                        "GitHub returned a truncated repository tree. "
                                + "Indexing was stopped to prevent incomplete indexing."
                );
            }

            List<Map<String, Object>> files = listIndexableFiles(tree);

            int totalFiles = files.size();
            int processedFiles = 0;
            int successfulFiles = 0;
            int failedFiles = 0;
            int totalChunks = 0;

            updateProgress(
                    repoId,
                    totalFiles,
                    0,
                    repo.getChunkCount(),
                    IndexStatus.INDEXING,
                    null
            );

            // 2. Process each eligible file.
            for (Map<String, Object> entry : files) {

                String path = String.valueOf(entry.get("path"));

                long fileSize = entry.get("size") instanceof Number n
                        ? n.longValue()
                        : 0L;

                String language = fileFilter.detectLanguage(path);

                try {

                    indexedFileService.markIndexing(
                            repoId,
                            newVersion,
                            path,
                            language,
                            fileSize
                    );

                    String content = gitHubApiClient.getFileContent(
                            token,
                            repo.getOwner(),
                            repo.getName(),
                            path
                    );

                    if (content == null) {
                        throw new IllegalStateException(
                                "GitHub returned empty file content"
                        );
                    }

                    // Generate chunks with the new index version.
                    List<Document> chunks = codeChunker.chunkFile(
                            repoId.toString(),
                            path,
                            content,
                            newVersion
                    );

                    // Insert this file's vectors into the staging version.
                    if (!chunks.isEmpty()) {
                        vectorStore.add(chunks);
                    }

                    // Mark ready only after vector insertion succeeds.
                    indexedFileService.markReady(
                            repoId,
                            newVersion,
                            path,
                            language,
                            fileSize,
                            content,
                            chunks.size()
                    );

                    successfulFiles++;
                    totalChunks += chunks.size();

                } catch (Exception ex) {

                    failedFiles++;

                    indexedFileService.markFailed(
                            repoId,
                            newVersion,
                            path
                    );

                    log.warn(
                            "Failed to index file {} in {}: {}",
                            path,
                            repo.getFullName(),
                            ex.getMessage()
                    );
                }

                processedFiles++;

                if (processedFiles % PROGRESS_EVERY_N_FILES == 0
                        || processedFiles == totalFiles) {

                    updateProgress(
                            repoId,
                            totalFiles,
                            processedFiles,
                            repo.getChunkCount(),
                            IndexStatus.INDEXING,
                            null
                    );
                }

                rateLimiter.pause();
            }

            // 3. Handle incomplete indexing.
            if (failedFiles > 0) {

                // Keep staging vectors and manifest records together.
                // They remain inactive and are excluded from RAG retrieval.
                IndexStatus status = successfulFiles == 0
                        ? IndexStatus.FAILED
                        : IndexStatus.PARTIAL;

                String message = successfulFiles == 0
                        ? "All eligible files failed to index."
                        : failedFiles + " of " + totalFiles
                        + " files failed to index. "
                        + "The previous active index was preserved.";

                updateProgress(
                        repoId,
                        totalFiles,
                        processedFiles,
                        repo.getChunkCount(),
                        status,
                        message
                );

                log.warn(
                        "Repository {} indexing incomplete. "
                                + "Successful: {}, failed: {}. "
                                + "Previous version remains active.",
                        repo.getFullName(),
                        successfulFiles,
                        failedFiles
                );

                return;
            }

            // 4. Activate the new version only after full success.
            Repository latestRepo = repositoryRepository.findById(repoId)
                    .orElseThrow(() ->
                            new NotFoundException("Repository not found"));

            latestRepo.setActiveIndexVersion(newVersion);
            latestRepo.setIndexStatus(IndexStatus.READY);
            latestRepo.setFilesTotal(totalFiles);
            latestRepo.setFilesProcessed(processedFiles);
            latestRepo.setChunkCount(totalChunks);
            latestRepo.setIndexedAt(Instant.now());
            latestRepo.setErrorMessage(null);
            latestRepo.setUpdatedAt(Instant.now());

            repositoryRepository.save(latestRepo);
            activated = true;
            log.info(
                    "Activated index version {} for {}. "
                            + "Files: {}, chunks: {}",
                    newVersion,
                    repo.getFullName(),
                    successfulFiles,
                    totalChunks
            );


// 5. Clean up the old version only after activation.
            if (previousVersion != null
                    && !previousVersion.equals(newVersion)) {

                boolean vectorsDeleted =
                        deleteVectorsByVersion(repoId, previousVersion);

                if (vectorsDeleted) {
                    indexedFileService.deleteVersion(
                            repoId,
                            previousVersion
                    );
                } else {
                    log.warn(
                            "Old vector cleanup failed for repository {}. "
                                    + "Keeping old file manifest for version {}.",
                            repoId,
                            previousVersion
                    );
                }
            }


        } catch (Exception ex) {

            // Never delete a version after it has been activated.
            if (!activated) {
                deleteVectorsByVersion(repoId, newVersion);
            }

            throw ex;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listIndexableFiles(
            Map<String, Object> tree) {

        if (tree == null || tree.get("tree") == null) {
            throw new IllegalStateException(
                    "GitHub returned an invalid repository tree"
            );
        }

        List<Map<String, Object>> entries =
                (List<Map<String, Object>>) tree.get("tree");

        List<Map<String, Object>> result = new ArrayList<>();

        for (Map<String, Object> entry : entries) {

            if (!"blob".equals(String.valueOf(entry.get("type")))) {
                continue;
            }

            String path = String.valueOf(entry.get("path"));

            long size = entry.get("size") instanceof Number n
                    ? n.longValue()
                    : 0L;

            if (fileFilter.isEligible(path, size, maxFileBytes)) {
                result.add(entry);
            }
        }

        return result;
    }

    private boolean deleteVectorsByVersion(
            UUID repositoryId,
            String indexVersion) {

        try {

            var feb = new FilterExpressionBuilder();

            var filter = feb.and(
                    feb.eq(
                            RagSettings.METADATA_REPO_ID,
                            repositoryId.toString()
                    ),
                    feb.eq(
                            RagSettings.METADATA_INDEX_VERSION,
                            indexVersion
                    )
            ).build();

            vectorStore.delete(filter);
            return true;

        } catch (Exception ex) {

            // Cleanup failure must never delete the active version.
            log.error(
                    "Could not clean up vector version {} for repository {}",
                    indexVersion,
                    repositoryId,
                    ex
            );
        }
        return false;
    }

    private void updateProgress(
            UUID repoId,
            int total,
            int processed,
            int chunks,
            IndexStatus status,
            String error) {

        repositoryRepository.findById(repoId).ifPresent(repo -> {

            repo.setFilesTotal(total);
            repo.setFilesProcessed(processed);
            repo.setChunkCount(chunks);
            repo.setIndexStatus(status);
            repo.setErrorMessage(error);
            repo.setUpdatedAt(Instant.now());

            repositoryRepository.save(repo);
        });
    }

    private void markFailed(UUID repoId, String message) {

        repositoryRepository.findById(repoId).ifPresent(repo -> {

            repo.setIndexStatus(IndexStatus.FAILED);

            repo.setErrorMessage(
                    message != null && message.length() > 2000
                            ? message.substring(0, 2000)
                            : message
            );

            repo.setUpdatedAt(Instant.now());

            repositoryRepository.save(repo);
        });
    }
}
