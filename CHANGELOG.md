# Changelog

Toutes les évolutions notables du projet sont documentées ici.
Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), versionnage [SemVer](https://semver.org/lang/fr/).

## [Non publié]

### Sécurité
- Secrets retirés de `application.properties` : configuration par variables d'environnement / `.env`.
- Un refresh token n'est plus accepté comme access token.
- Les tokens SDK sont des JWT liés au projet ; `verify-token` refuse un token d'un autre projet.
- Le login OAuth du SDK renvoie un vrai JWT (et non un UUID invérifiable) et refuse les comptes désactivés.
- Mots de passe aléatoires des comptes OAuth désormais hachés (BCrypt).
- Tokens de réinitialisation de mot de passe cloisonnés par projet.
- CORS : origines explicites pour `/api/**`, sans cookies pour `/sdk/**`.
- Annulation d'invitation limitée au projet concerné ; seuls les rôles `ADMIN` et `MEMBER` sont attribuables.
- Protection SSRF des webhooks (adresses internes refusées) et délais réseau bornés.
- Échappement HTML du nom de projet dans les emails ; paramètres de redirection OAuth encodés.
- Tokens révoqués lors d'un changement d'email ; secret JWT de 32 octets minimum exigé.

### Ajouté
- Dockerfile (utilisateur non root, healthcheck) et `docker-compose.yml` avec MySQL.
- Endpoint `/actuator/health` ; documentation OpenAPI enrichie (le bouton « Authorize » de Swagger fonctionne).
- Analyse CodeQL et build de l'image Docker en CI.
- Démarrage possible avec seulement `JWT_SECRET` (OAuth et SMTP facultatifs).
- Format d'erreur JSON unique (`status`, `message`, `errors`) via `GlobalExceptionHandler`.
- Réponse 401 (au lieu d'une redirection) pour les requêtes `/api/**` non authentifiées.
- Tests : `JwtUtil`, validation des webhooks et tests d'intégration de sécurité (H2 + MockMvc).
- Couverture JaCoCo, CI GitHub Actions, Dependabot, fichiers de contribution.

### Modifié
- Spring Boot 3.4.3 → 3.5.16, JJWT 0.12.7, springdoc 2.8.17 ; H2 limité aux tests.
- Les admins d'un projet peuvent gérer ses webhooks (le propriétaire seul auparavant, avec une erreur 500).
- Un email déjà utilisé renvoie 409.

### Corrigé
- Erreur 500 lorsque deux tokens étaient émis dans la même seconde (identifiant `jti` unique).

### Supprimé
- Classes vides (`AdminController`, `UserController`, `UserService`, `UserNotFoundException`),
  `schema.sql` et `data.sql` vides.
