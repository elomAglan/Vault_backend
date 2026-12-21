package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.LoginRequestDTO;
import com.vault.vault_backend.dto.LoginResponseDTO;
import com.vault.vault_backend.dto.RefreshTokenRequestDTO;
import com.vault.vault_backend.dto.UserRegisterDTO;
import com.vault.vault_backend.model.AuditLog;
import com.vault.vault_backend.model.Role;
import com.vault.vault_backend.model.Token;
import com.vault.vault_backend.model.Token.TokenType;
import com.vault.vault_backend.model.User;
import com.vault.vault_backend.repository.AuditLogRepository;
import com.vault.vault_backend.repository.TokenRepository;
import com.vault.vault_backend.repository.UserRepository;
import com.vault.vault_backend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    // ===================== REGISTER =====================
    @Transactional
    public LoginResponseDTO register(UserRegisterDTO dto, String ipAddress) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }

        User user = User.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(Role.USER)
                .enabled(true)
                .build();

        userRepository.save(user);

        saveAuditLog(user, "REGISTER", ipAddress, "Nouvel utilisateur créé");

        return generateTokensAndBuildResponse(user);
    }

    // ===================== LOGIN =====================
    @Transactional
    public LoginResponseDTO login(LoginRequestDTO dto, String ipAddress) {
        User user = userRepository.findByEmail(dto.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect"));

        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            saveAuditLog(user, "LOGIN_FAILED", ipAddress, "Mot de passe incorrect");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        }

        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte désactivé");
        }

        tokenRepository.revokeAllUserTokens(user.getId());

        saveAuditLog(user, "LOGIN", ipAddress, "Connexion réussie");

        return generateTokensAndBuildResponse(user);
    }

    // ===================== REFRESH =====================
    @Transactional
    public LoginResponseDTO refresh(RefreshTokenRequestDTO dto) {
        Token storedToken = tokenRepository.findByToken(dto.getRefreshToken())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token invalide"));

        if (storedToken.isExpired() || storedToken.isRevoked()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expiré ou révoqué");
        }

        if (storedToken.getTokenType() != TokenType.REFRESH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token type invalide");
        }

        User user = storedToken.getUser();

        if (jwtUtil.isTokenExpired(dto.getRefreshToken())) {
            storedToken.setExpired(true);
            tokenRepository.save(storedToken);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expiré");
        }

        tokenRepository.revokeAllUserTokens(user.getId());

        return generateTokensAndBuildResponse(user);
    }

    // ===================== LOGOUT =====================
    @Transactional
    public void logout(String authHeader, String ipAddress) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token manquant");
        }

        String jwt = authHeader.substring(7);
        String email = jwtUtil.extractEmail(jwt);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));

        tokenRepository.revokeAllUserTokens(user.getId());

        saveAuditLog(user, "LOGOUT", ipAddress, "Déconnexion réussie");
    }

    // ===================== UTILITAIRES =====================
    private LoginResponseDTO generateTokensAndBuildResponse(User user) {
        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        saveToken(user, accessToken, TokenType.ACCESS);
        saveToken(user, refreshToken, TokenType.REFRESH);

        return LoginResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessTokenTtlSeconds())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .build();
    }

    private void saveToken(User user, String tokenValue, TokenType tokenType) {
        Token token = Token.builder()
                .token(tokenValue)
                .tokenType(tokenType)
                .expired(false)
                .revoked(false)
                .user(user)
                .expiresAt(tokenType == TokenType.ACCESS
                        ? LocalDateTime.now().plusMinutes(15)
                        : LocalDateTime.now().plusDays(7))
                .build();
        tokenRepository.save(token);
    }

    private void saveAuditLog(User user, String action, String ipAddress, String details) {
        AuditLog log = AuditLog.builder()
                .user(user)
                .action(action)
                .ipAddress(ipAddress)
                .details(details)
                .build();
        auditLogRepository.save(log);
    }
}