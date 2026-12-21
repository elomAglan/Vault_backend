package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.model.Role;
import com.vault.vault_backend.model.Token;
import com.vault.vault_backend.model.Token.TokenType;
import com.vault.vault_backend.model.User;
import com.vault.vault_backend.repository.TokenRepository;
import com.vault.vault_backend.repository.UserRepository;
import com.vault.vault_backend.util.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OAuthService {

    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Map<String, String> processOAuthUser(OAuth2User oAuth2User, String provider) {
        String email = extractEmail(oAuth2User, provider);
        String firstName = extractFirstName(oAuth2User, provider);
        String lastName = extractLastName(oAuth2User, provider);

        if (email == null) {
            throw ApiException.badRequest("Email introuvable depuis " + provider);
        }

        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User newUser = User.builder()
                    .email(email)
                    .firstName(firstName)
                    .lastName(lastName)
                    // Mot de passe aléatoire haché : connexion via OAuth (ou après un reset)
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .role(Role.USER)
                    .enabled(true)
                    .build();
            return userRepository.save(newUser);
        });

        if (!user.isEnabled()) {
            throw ApiException.forbidden("Compte désactivé");
        }

        // Révoque anciens tokens
        tokenRepository.revokeAllUserTokens(user.getId());

        // Génère nouveaux tokens
        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        // Sauvegarde tokens
        saveToken(user, accessToken, TokenType.ACCESS);
        saveToken(user, refreshToken, TokenType.REFRESH);

        return Map.of(
                "accessToken", accessToken,
                "refreshToken", refreshToken,
                "email", user.getEmail(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName()
        );
    }

    private void saveToken(User user, String token, TokenType type) {
        tokenRepository.save(Token.builder()
                .token(token)
                .tokenType(type)
                .user(user)
                .expired(false)
                .revoked(false)
                .expiresAt(LocalDateTime.now().plusDays(type == TokenType.ACCESS ? 1 : 30))
                .build());
    }

    private String extractEmail(OAuth2User user, String provider) {
        return user.getAttribute("email");
    }

    private String extractFirstName(OAuth2User user, String provider) {
        if ("github".equals(provider)) {
            String name = user.getAttribute("name");
            if (name != null && name.contains(" ")) {
                return name.split(" ")[0];
            }
            return name != null ? name : user.getAttribute("login");
        }
        return user.getAttribute("given_name");
    }

    private String extractLastName(OAuth2User user, String provider) {
        if ("github".equals(provider)) {
            String name = user.getAttribute("name");
            if (name != null && name.contains(" ")) {
                return name.split(" ", 2)[1];
            }
            return "";
        }
        return user.getAttribute("family_name");
    }
}