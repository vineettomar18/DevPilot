

package com.devpilot.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.devpilot.entity.IndexedFile;
import com.devpilot.entity.IndexedFileStatus;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IndexedFileRepository extends JpaRepository<IndexedFile, UUID> {

    List<IndexedFile> findByRepositoryIdAndIndexVersion(
            UUID repositoryId,
            String indexVersion
    );

    Optional<IndexedFile> findByRepositoryIdAndFilePathAndIndexVersion(
            UUID repositoryId,
            String filePath,
            String indexVersion
    );

    List<IndexedFile> findByRepositoryIdAndIndexVersionAndStatus(
            UUID repositoryId,
            String indexVersion,
            IndexedFileStatus status
    );

    long countByRepositoryIdAndIndexVersion(
            UUID repositoryId,
            String indexVersion
    );

    long countByRepositoryIdAndIndexVersionAndStatus(
            UUID repositoryId,
            String indexVersion,
            IndexedFileStatus status
    );

    void deleteByRepositoryIdAndIndexVersion(
            UUID repositoryId,
            String indexVersion
    );
}
