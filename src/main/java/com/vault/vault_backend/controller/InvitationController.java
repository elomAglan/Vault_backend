package com.vault.vault_backend.controller;

import com.vault.vault_backend.service.TeamService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/invitations")
@RequiredArgsConstructor
@Tag(name = "Invitations")
public class InvitationController {

    private final TeamService teamService;

    @PostMapping("/accept/{token}")
    public ResponseEntity<?> acceptInvitation(@PathVariable String token) {
        teamService.acceptInvitation(token);
        return ResponseEntity.ok(Map.of("message", "Invitation acceptée"));
    }
}