## Description

<!-- Que fait cette PR et pourquoi ? Référencez l'issue : Closes #123 -->

## Type de changement

- [ ] Correction de bug
- [ ] Nouvelle fonctionnalité
- [ ] Correction de sécurité
- [ ] Refactorisation / maintenance
- [ ] Documentation

## Checklist

- [ ] `./mvnw verify` passe en local
- [ ] Des tests couvrent le changement
- [ ] Aucun secret ni fichier `.env` n'est commité
- [ ] Les nouvelles variables d'environnement sont documentées dans `.env.example` et le README
- [ ] Les accès aux ressources d'un projet sont vérifiés (`ProjectAccessService`, filtrage par `projectId`)
- [ ] Le CHANGELOG est mis à jour si nécessaire
