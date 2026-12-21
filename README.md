# Vault Backend

[![CI](https://github.com/elomAglan/Vault_backend/actions/workflows/ci.yml/badge.svg)](https://github.com/elomAglan/Vault_backend/actions/workflows/ci.yml)
[![CodeQL](https://github.com/elomAglan/Vault_backend/actions/workflows/codeql.yml/badge.svg)](https://github.com/elomAglan/Vault_backend/actions/workflows/codeql.yml)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

API Spring Boot de **SecureVault**, un service d'authentification « clé en main » pour développeurs.
Elle alimente le dashboard [Secure_vault_hub](https://github.com/elomAglan/Secure_vault_hub) et expose
un SDK que les applications clientes utilisent pour inscrire et connecter leurs propres utilisateurs.

## Fonctionnalités

**Dashboard (comptes développeurs)**
- Inscription, connexion, rotation des tokens (access 15 min / refresh 7 jours), déconnexion
- Connexion Google et GitHub (OAuth2)
- Réinitialisation du mot de passe par email
- Projets avec clé publique / clé secrète, thème et fournisseurs d'authentification
- Équipes : invitations par email, rôles `OWNER`, `ADMIN`, `MEMBER`
- Webhooks (`USER_CREATED`, `USER_LOGIN`, `USER_DISABLED`, `USER_ENABLED`, `USER_DELETED`)
- Statistiques et journal d'activité

**SDK (utilisateurs finaux d'un projet)**
- Inscription / connexion par email + mot de passe, Google ou GitHub
- JWT liés au projet : un token émis pour un projet est refusé par tous les autres
- Réinitialisation du mot de passe, sessions
- API d'administration protégée par la clé secrète (`X-Secret-Key`) : liste, recherche,
  activation/désactivation, suppression des utilisateurs, vérification de token

## Architecture

```mermaid
flowchart LR
    Dev[Développeur] -->|Bearer JWT| Dash[Dashboard Next.js]
    Dash -->|/api/**| API[Vault Backend]
    App[Application cliente] -->|/sdk/publicKey/**| API
    Server[Serveur du client] -->|/sdk/admin/** + X-Secret-Key| API
    API --> DB[(MySQL)]
    API -->|SMTP| Mail[Emails]
    API -->|webhooks| Server
    API <-->|OAuth2| IdP[Google / GitHub]
```

## Stack

Java 17 · Spring Boot 3.5 · Spring Security · JJWT · Spring Data JPA · MySQL 8 · springdoc-openapi ·
JUnit 5 / MockMvc / H2 · JaCoCo

## Démarrage rapide

### Avec Docker (le plus simple)

```bash
git clone https://github.com/elomAglan/Vault_backend.git
cd Vault_backend
cp .env.example .env      # renseignez au moins JWT_SECRET
docker compose up --build
```

MySQL et l'API démarrent ensemble. Vérifiez : `curl http://localhost:8080/actuator/health`.

### Sans Docker

Prérequis : JDK 17+, MySQL 8 (ou compatible).

```bash
git clone https://github.com/elomAglan/Vault_backend.git
cd Vault_backend

cp .env.example .env      # puis renseignez les valeurs
./mvnw spring-boot:run    # Windows : mvnw.cmd spring-boot:run
```

L'API écoute sur `http://localhost:8080`. La documentation interactive est disponible sur
`http://localhost:8080/swagger-ui.html`.

### Configuration

Toute la configuration passe par des variables d'environnement. En local, elles peuvent être
placées dans un fichier `.env` à la racine (chargé automatiquement, ignoré par Git).
Voir [.env.example](.env.example) pour la liste complète.

| Variable | Rôle |
|----------|------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Connexion MySQL |
| `JWT_SECRET` | Clé de signature HMAC, **32 caractères minimum** (`openssl rand -base64 48`) |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Compte SMTP (mot de passe d'application Gmail par défaut) |
| `FRONTEND_URL`, `BACKEND_URL` | URLs publiques du dashboard et de l'API |
| `CORS_ALLOWED_ORIGINS` | Origines autorisées pour `/api/**` (séparées par des virgules) |
| `GOOGLE_CLIENT_*`, `GITHUB_CLIENT_*` | OAuth du dashboard |
| `SDK_GOOGLE_*`, `SDK_GITHUB_*` | OAuth du SDK |
| `WEBHOOKS_ALLOW_PRIVATE_HOSTS` | `true` uniquement en développement, pour appeler un webhook sur `localhost` |

Seul `JWT_SECRET` est obligatoire : l'application refuse de démarrer s'il est absent ou trop court.
Sans identifiants OAuth, la connexion Google/GitHub est simplement inactive ; sans SMTP, les emails ne partent pas.

## API

| Préfixe | Authentification | Description |
|---------|------------------|-------------|
| `/api/auth/**` | publique | Inscription, connexion, refresh, mot de passe oublié |
| `/api/profile/**` | Bearer | Profil, mot de passe, préférences, suppression du compte |
| `/api/projects/**` | Bearer | Projets, équipe, webhooks |
| `/api/invitations/**` | Bearer | Acceptation des invitations |
| `/api/dashboard/**` | Bearer | Statistiques |
| `/sdk/{publicKey}/auth/**` | clé publique | Inscription / connexion des utilisateurs finaux |
| `/sdk/admin/**` | `X-Secret-Key` | Administration des utilisateurs d'un projet |
| `/actuator/health` | publique | Sonde de santé |

Toutes les erreurs suivent le même format :

```json
{ "status": 400, "message": "Données invalides", "errors": { "email": "Email invalide" } }
```

## Tests

```bash
./mvnw verify
```

Les tests utilisent une base H2 en mémoire et le profil `test` : aucun service externe n'est nécessaire.
Le rapport de couverture JaCoCo est généré dans `target/site/jacoco/index.html`.

## Structure

```text
src/main/java/com/vault/vault_backend/
├── config/       Sécurité, filtre JWT, CORS, OAuth, Swagger
├── controller/   Endpoints REST (dashboard et SDK)
├── dto/          Objets d'entrée / sortie validés
├── exception/    ApiException et gestionnaire d'erreurs global
├── model/        Entités JPA
├── repository/   Accès aux données
├── service/      Logique métier
└── util/         JWT, validation des URLs de webhook
```

## Limites connues

- Le paramètre OAuth `state` du SDK contient la clé publique du projet, sans jeton anti-CSRF.
- L'inscription via le SDK ne vérifie pas encore l'adresse email.
- Le secret de webhook est transmis tel quel dans l'en-tête `X-Vault-Secret` (pas de signature HMAC du corps).
- La migration vers Spring Boot 4 reste à faire.

## Contribuer

Les contributions sont les bienvenues : lisez [CONTRIBUTING.md](CONTRIBUTING.md) et le
[code de conduite](CODE_OF_CONDUCT.md). Pour signaler une faille, suivez [SECURITY.md](SECURITY.md).

## Licence

[MIT](LICENSE) © Elom AGLAN
