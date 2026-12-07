
package com.devpilot.controllers;

import java.util.UUID;

import com.devpilot.dto.TestGeneratorRequest;
import com.devpilot.dto.TestGeneratorResponse;
import com.devpilot.security.CurrentUser;
import com.devpilot.service.TestGeneratorService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/test-generator")
@RequiredArgsConstructor
public class TestGeneratorController {

    private final TestGeneratorService testGeneratorService;
    private final CurrentUser currentUser;

    @PostMapping("/generate")
    public ResponseEntity<TestGeneratorResponse> generateTests(
            @Valid @RequestBody TestGeneratorRequest request) {

        UUID userId = currentUser.require().getId();

        TestGeneratorResponse response =
                testGeneratorService.generate(userId, request);

        return ResponseEntity.ok(response);
    }
}

