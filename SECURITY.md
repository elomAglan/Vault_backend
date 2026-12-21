# Politique de sécurité

## Versions supportées

Seule la dernière version de la branche `main` reçoit des correctifs de sécurité.

## Signaler une vulnérabilité

**N'ouvrez pas d'issue publique.** Utilisez l'un de ces canaux privés :

- [Signalement privé GitHub](https://github.com/elomAglan/Vault_backend/security/advisories/new)
- Email : aglanelom00@gmail.com

Merci d'indiquer :

- l'endpoint ou le composant concerné ;
- les étapes de reproduction (requêtes, payloads) ;
- l'impact estimé (fuite de données, élévation de privilèges, contournement d'authentification…).

Vous recevrez un accusé de réception sous 72 heures. Une fois la faille corrigée, elle pourra être
rendue publique d'un commun accord, avec mention de votre contribution si vous le souhaitez.

## Bonnes pratiques de déploiement

- Générez un `JWT_SECRET` aléatoire d'au moins 32 octets, propre à chaque environnement.
- Ne commitez jamais de fichier `.env` ; utilisez le gestionnaire de secrets de votre hébergeur.
- Limitez `CORS_ALLOWED_ORIGINS` aux domaines réels du dashboard.
- Laissez `WEBHOOKS_ALLOW_PRIVATE_HOSTS` à `false` en production (protection SSRF).
- Servez l'API uniquement en HTTPS.
