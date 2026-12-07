

package com.devpilot.controllers;

import com.devpilot.dto.ArchitectureRequest;
import com.devpilot.dto.ArchitectureResponse;
import com.devpilot.security.CurrentUser;
import com.devpilot.service.ArchitectureService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/architecture")
@RequiredArgsConstructor
public class ArchitectureController {

    private final CurrentUser currentUser;
    private final ArchitectureService architectureService;

    @PostMapping("/generate")
    public ArchitectureResponse generate(
            @Valid @RequestBody ArchitectureRequest request) {

        return architectureService.generate(
                currentUser.require().getId(),
                request
        );
    }
}

