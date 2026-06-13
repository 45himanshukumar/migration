package com.poc.migration_poc.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "OAuth2 authentication endpoints")
@Slf4j
public class AuthController {

    @GetMapping("/success")
    @Operation(summary = "OAuth2 login success callback",
            description = "Redirected here after successful OAuth2 authentication")
    public ResponseEntity<Map<String, Object>> loginSuccess(
            @AuthenticationPrincipal OAuth2User principal) {

        String userName = principal.getAttribute("name");
        log.info("OAuth2 login successful for user: {}", (Object) userName);

        Map<String, Object> response = Map.of(
                "status", "SUCCESS",
                "message", "Authentication successful",
                "user", Map.of(
                        "name", principal.getAttribute("name") != null ? principal.getAttribute("name") : "Unknown",
                        "email", principal.getAttribute("email") != null ? principal.getAttribute("email") : "N/A"
                )
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/failure")
    @Operation(summary = "OAuth2 login failure callback",
            description = "Redirected here after failed OAuth2 authentication")
    public ResponseEntity<Map<String, String>> loginFailure() {
        log.warn("OAuth2 login failed");

        Map<String, String> response = Map.of(
                "status", "FAILED",
                "message", "Authentication failed. Please try again."
        );

        return ResponseEntity.status(401).body(response);
    }

    @GetMapping("/user")
    @Operation(summary = "Get current authenticated user info",
            description = "Returns the currently authenticated user's profile information")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "status", "UNAUTHENTICATED",
                    "message", "No user is currently authenticated"
            ));
        }

        Map<String, Object> response = Map.of(
                "status", "AUTHENTICATED",
                "attributes", principal.getAttributes()
        );

        return ResponseEntity.ok(response);
    }
}
