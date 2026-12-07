
package com.devpilot.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ArchitectureRequest(
        @NotNull UUID repositoryId
) {
}
