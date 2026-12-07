
package com.devpilot.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TestGeneratorRequest(

        @NotNull
        UUID repositoryId,

        @NotBlank
        String filePath

) {
}
