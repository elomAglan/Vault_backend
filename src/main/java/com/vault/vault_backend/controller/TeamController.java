package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.InviteMemberDTO;
import com.vault.vault_backend.dto.InvitationResponseDTO;
import com.vault.vault_backend.dto.TeamMemberResponseDTO;
import com.vault.vault_backend.service.TeamService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/team")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Team")
public class TeamController {

    private final TeamService teamService;

    @GetMapping("/members")
    public ResponseEntity<List<TeamMemberResponseDTO>> getMembers(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(teamService.getMembers(projectId));
    }

    @PostMapping("/invite")
    public ResponseEntity<InvitationResponseDTO> invite(
            @PathVariable Long projectId,
            @Valid @RequestBody InviteMemberDTO dto
    ) {
        return ResponseEntity.ok(teamService.invite(projectId, dto));
    }

    @GetMapping("/invitations")
    public ResponseEntity<List<InvitationResponseDTO>> getPendingInvitations(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(teamService.getPendingInvitations(projectId));
    }

    @DeleteMapping("/invitations/{invitationId}")
    public ResponseEntity<?> cancelInvitation(
            @PathVariable Long projectId,
            @PathVariable Long invitationId
    ) {
        teamService.cancelInvitation(projectId, invitationId);
        return ResponseEntity.ok(Map.of("message", "Invitation annulée"));
    }

    @DeleteMapping("/members/{memberId}")
    public ResponseEntity<?> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long memberId
    ) {
        teamService.removeMember(projectId, memberId);
        return ResponseEntity.ok(Map.of("message", "Membre retiré"));
    }

    @PatchMapping("/members/{memberId}/role")
    public ResponseEntity<TeamMemberResponseDTO> changeMemberRole(
            @PathVariable Long projectId,
            @PathVariable Long memberId,
            @RequestBody Map<String, String> body
    ) {
        return ResponseEntity.ok(
                teamService.changeMemberRole(projectId, memberId, body.get("role"))
        );
    }
}