# Guide de contribution

Merci de votre intérêt pour **Vault Backend** ! Ce document décrit la marche à suivre pour contribuer.

## Prérequis

- JDK 17 ou plus récent (Temurin recommandé)
- MySQL 8 pour lancer l'application (les tests utilisent H2, aucune base n'est nécessaire)
- Le wrapper Maven fourni (`./mvnw`) : inutile d'installer Maven

## Démarrage rapide

```bash
# 1. Forkez le dépôt puis clonez votre fork
git clone https://github.com/VOTRE_PSEUDO/Vault_backend.git
cd Vault_backend

# 2. Créez votre configuration locale (jamais commitée)
cp .env.example .env

# 3. Lancez les tests
./mvnw verify

# 4. Lancez l'API
./mvnw spring-boot:run
```

## Convention de commits

Le projet suit les [Conventional Commits](https://www.conventionalcommits.org/) :

| Type | Usage |
|------|-------|
| `feat` | Nouvelle fonctionnalité |
| `fix` | Correction de bug |
| `security` | Correction de sécurité |
| `docs` | Documentation uniquement |
| `refactor` | Refactorisation sans changement de comportement |
| `test` | Ajout ou correction de tests |
| `chore` | Maintenance (build, dépendances) |
| `ci` | Configuration de l'intégration continue |

Exemples : `feat(sdk): add email verification`, `fix(team): reject unknown roles`.

## Workflow

1. Créez une branche depuis `main` : `git checkout -b feat/ma-fonctionnalite`.
2. Écrivez le code **et ses tests** (`src/test/java`).
3. Vérifiez que `./mvnw verify` passe.
4. Ouvrez une Pull Request en remplissant le modèle.

## Règles de code

- **Aucun secret dans le code** : toute valeur sensible passe par une variable d'environnement
  documentée dans `.env.example`.
- Les erreurs métier sont levées avec `ApiException` (`badRequest`, `notFound`, `forbidden`…) ;
  `GlobalExceptionHandler` les transforme en réponse JSON. Pas de `RuntimeException` brute.
- Les endpoints d'un projet vérifient l'accès via `ProjectAccessService` et filtrent toujours par `projectId`.
- Les entrées sont validées par Bean Validation (`@Valid`, `@NotBlank`, `@Email`…).
- Messages d'erreur destinés à l'utilisateur en français, code et identifiants en anglais.

## Signaler un bug ou proposer une fonctionnalité

Utilisez les [modèles d'issues](https://github.com/elomAglan/Vault_backend/issues/new/choose).
Pour une **faille de sécurité**, n'ouvrez pas d'issue publique : suivez [SECURITY.md](SECURITY.md).

En contribuant, vous acceptez que votre contribution soit publiée sous [licence MIT](LICENSE)
et vous vous engagez à respecter le [code de conduite](CODE_OF_CONDUCT.md).
