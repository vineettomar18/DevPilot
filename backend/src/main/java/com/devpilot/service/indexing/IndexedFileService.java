

package com.devpilot.service.indexing;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import com.devpilot.entity.IndexedFile;
import com.devpilot.entity.IndexedFileStatus;
import com.devpilot.repository.IndexedFileRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class IndexedFileService {

    private final IndexedFileRepository indexedFileRepository;

    @Transactional
    public void markIndexing(
            UUID repositoryId,
            String indexVersion,
            String filePath,
            String language,
            long fileSize) {

        IndexedFile file = indexedFileRepository
                .findByRepositoryIdAndFilePathAndIndexVersion(
                        repositoryId,
                        filePath,
                        indexVersion
                )
                .orElseGet(() -> IndexedFile.builder()
                        .repositoryId(repositoryId)
                        .indexVersion(indexVersion)
                        .filePath(filePath)
                        .build());

        file.setLanguage(language);
        file.setFileSize(fileSize);
        file.setStatus(IndexedFileStatus.INDEXING);

        indexedFileRepository.save(file);
    }

    @Transactional
    public void markReady(
            UUID repositoryId,
            String indexVersion,
            String filePath,
            String language,
            long fileSize,
            String content,
            int chunkCount) {

        IndexedFile file = indexedFileRepository
                .findByRepositoryIdAndFilePathAndIndexVersion(
                        repositoryId,
                        filePath,
                        indexVersion
                )
                .orElseGet(() -> IndexedFile.builder()
                        .repositoryId(repositoryId)
                        .indexVersion(indexVersion)
                        .filePath(filePath)
                        .build());

        file.setLanguage(language);
        file.setFileSize(fileSize);
        file.setContentHash(calculateHash(content));
        file.setChunkCount(chunkCount);
        file.setStatus(IndexedFileStatus.READY);
        file.setIndexedAt(Instant.now());

        indexedFileRepository.save(file);
    }

    @Transactional
    public void markFailed(
            UUID repositoryId,
            String indexVersion,
            String filePath) {

        indexedFileRepository
                .findByRepositoryIdAndFilePathAndIndexVersion(
                        repositoryId,
                        filePath,
                        indexVersion
                )
                .ifPresent(file -> {
                    file.setStatus(IndexedFileStatus.FAILED);
                    indexedFileRepository.save(file);
                });
    }

    private String calculateHash(String content) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    content.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    e
            );
        }
    }
    @Transactional
    public void deleteVersion(UUID repositoryId, String indexVersion) {
        indexedFileRepository.deleteByRepositoryIdAndIndexVersion(
                repositoryId,
                indexVersion
        );
    }
}

