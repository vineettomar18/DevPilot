package com.devpilot.controllers;

import com.devpilot.dto.CodeReviewRequest;
import com.devpilot.dto.CodeReviewResponse;
import com.devpilot.security.CurrentUser;
import com.devpilot.service.CodeReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/code-review")
@RequiredArgsConstructor
public class CodeReviewController {

    private final CurrentUser currentUser;
    private final CodeReviewService codeReviewService;

    @PostMapping
    public CodeReviewResponse review(
            @Valid @RequestBody CodeReviewRequest request) {

        return codeReviewService.review(
                currentUser.require().getId(),
                request
        );
    }
}
