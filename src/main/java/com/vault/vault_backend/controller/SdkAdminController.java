package com.vault.vault_backend.controller;

import com.vault.vault_backend.service.SdkAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/sdk/admin")
@RequiredArgsConstructor
@Tag(name = "SDK Admin", description = "Routes sécurisées par secretKey")
public class SdkAdminController {

    private final SdkAdminService sdkAdminService;

    @GetMapping("/users")
    @Operation(summary = "Lister tous les utilisateurs du projet")
    public ResponseEntity<?> getUsers(
            @RequestHeader("X-Secret-Key") String secretKey
    ) {
        return ResponseEntity.ok(sdkAdminService.getUsers(secretKey));
    }

    @DeleteMapping("/users/{email}")
    @Operation(summary = "Supprimer un utilisateur")
    public ResponseEntity<?> deleteUser(
            @RequestHeader("X-Secret-Key") String secretKey,
            @PathVariable String email
    ) {
        sdkAdminService.deleteUser(secretKey, email);
        return ResponseEntity.ok(Map.of("message", "Utilisateur supprimé"));
    }

    @PatchMapping("/users/{email}/disable")
    @Operation(summary = "Désactiver un utilisateur")
    public ResponseEntity<?> disableUser(
            @RequestHeader("X-Secret-Key") String secretKey,
            @PathVariable String email
    ) {
        sdkAdminService.disableUser(secretKey, email);
        return ResponseEntity.ok(Map.of("message", "Utilisateur désactivé"));
    }

    @PatchMapping("/users/{email}/enable")
    @Operation(summary = "Activer un utilisateur")
    public ResponseEntity<?> enableUser(
            @RequestHeader("X-Secret-Key") String secretKey,
            @PathVariable String email
    ) {
        sdkAdminService.enableUser(secretKey, email);
        return ResponseEntity.ok(Map.of("message", "Utilisateur activé"));
    }

    @PostMapping("/verify-token")
    @Operation(summary = "Vérifier un token JWT")
    public ResponseEntity<?> verifyToken(
            @RequestHeader("X-Secret-Key") String secretKey,
            @RequestBody Map<String, String> body
    ) {
        return ResponseEntity.ok(sdkAdminService.verifyToken(secretKey, body.get("token")));
    }

    @GetMapping("/users/search")
    @Operation(summary = "Rechercher des utilisateurs avec pagination")
    public ResponseEntity<?> searchUsers(
            @RequestHeader("X-Secret-Key") String secretKey,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(sdkAdminService.searchUsers(secretKey, query, page, size));
    }
}