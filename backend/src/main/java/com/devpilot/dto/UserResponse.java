package com.devpilot.dto;

import java.util.UUID;

public record UserResponse (
        UUID id,
        Long githubId,
        String githubUserName,
        String displayName,
        String avatarUrl
){

}
