# Contribuer à Prisme

## Branches

`main` reste toujours publiable. Chaque changement passe par une branche courte et une pull request.

| Préfixe | Usage |
|---|---|
| `feat/` | nouvelle fonctionnalité |
| `fix/` | correction de bug |
| `docs/` | documentation seule |
| `chore/` | outillage, dépendances, configuration |
| `refactor/` | réorganisation sans changement de comportement |
| `test/` | tests seuls |

Exemple : `feat/effects-studio`.

## Commits

Format [Conventional Commits](https://www.conventionalcommits.org/fr/v1.0.0/) :

```text
<type>(<scope>): <description>

[corps optionnel]

[footer optionnel]
```

Types autorisés : `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `perf`, `build`, `ci`.
Scopes courants : `camera`, `imaging`, `settings`, `privacy`, `ui`, `docs`, `ci`.

Exemples :

```text
feat(camera): add Pixel 9 zoom presets
fix(privacy): strip EXIF from filtered exports
docs(readme): document GrapheneOS installation
```

## Pull requests

1. Rebasser la branche sur `main` avant de demander une revue.
2. Décrire le comportement observable, les tests effectués et les limites connues.
3. La CI doit passer (`testDebugUnitTest`, `lintDebug`, `assembleDebug`).
4. Une fonctionnalité visible doit être vérifiée sur un appareil ou un émulateur ; une compilation réussie ne suffit pas.
