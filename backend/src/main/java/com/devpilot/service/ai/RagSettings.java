
package com.devpilot.service.ai;

public final class RagSettings {

    /** Number of code chunks retrieved per semantic search. */
    public static final int TOP_K_CHUNKS = 8;

    /** Maximum time to keep an SSE stream open. */
    public static final long STREAM_TIMEOUT_MS = 180_000L;

    /** Repository ID stored in vector metadata. */
    public static final String METADATA_REPO_ID = "repoId";

    /** Active index version stored in vector metadata. */
    public static final String METADATA_INDEX_VERSION = "indexVersion";

    private RagSettings() {
    }
}
