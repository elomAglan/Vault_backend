package com.vault.vault_backend.util;

import com.vault.vault_backend.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * Protège les webhooks contre la SSRF : sans cette vérification, un utilisateur pourrait
 * faire appeler par le serveur des adresses internes (base de données, métadonnées cloud…).
 *
 * <p>En production ({@code app.webhooks.allow-private-hosts=false}), seules les URL http(s)
 * vers des adresses publiques sont acceptées. En développement, localhost est autorisé.
 */
@Component
public class WebhookUrlValidator {

    private final boolean allowPrivateHosts;

    public WebhookUrlValidator(@Value("${app.webhooks.allow-private-hosts:false}") boolean allowPrivateHosts) {
        this.allowPrivateHosts = allowPrivateHosts;
    }

    /** @throws ApiException 400 si l'URL est mal formée ou vise une adresse interne */
    public void validate(String url) {
        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("URL de webhook invalide");
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("https") && !scheme.equals("http")) {
            throw ApiException.badRequest("L'URL du webhook doit commencer par http:// ou https://");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw ApiException.badRequest("URL de webhook invalide");
        }
        if (allowPrivateHosts) {
            return;
        }

        try {
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (isInternal(address)) {
                    throw ApiException.badRequest("L'URL du webhook ne peut pas viser une adresse interne");
                }
            }
        } catch (UnknownHostException e) {
            throw ApiException.badRequest("Domaine du webhook introuvable");
        }
    }

    static boolean isInternal(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        // IPv6 unique-local (fc00::/7), équivalent des réseaux privés IPv4
        return address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
    }
}
