# Contributing to Prisme

## Branches

`main` is always releasable. Every change goes through a short-lived branch and a pull request.

| Prefix | Usage |
|---|---|
| `feat/` | new feature |
| `fix/` | bug fix |
| `docs/` | documentation only |
| `chore/` | tooling, dependencies, configuration |
| `refactor/` | reorganization without behavior change |
| `test/` | tests only |

Example: `feat/effects-studio`.

## Commits

Use [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/):

```text
<type>(<scope>): <description>

[optional body]

[optional footer]
```

Allowed types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `perf`, `build`, `ci`.
Common scopes: `camera`, `imaging`, `settings`, `privacy`, `ui`, `docs`, `ci`.

Examples:

```text
feat(camera): add zoom presets
fix(privacy): strip EXIF from filtered exports
docs(readme): document Android installation
```

To use the repository commit template:

```bash
git config commit.template .gitmessage
```

An optional local hook can reject non-conforming commit messages:

```bash
mkdir -p .git/hooks
cat > .git/hooks/commit-msg <<'EOF'
#!/bin/sh
if ! grep -Eq '^(feat|fix|docs|test|refactor|chore|perf|build|ci)(\([a-z0-9-]+\))?!?: .+' "$1"; then
  echo "Commit message does not follow CONTRIBUTING.md" >&2
  exit 1
fi
EOF
chmod +x .git/hooks/commit-msg
```

## Pull requests

1. Rebase your branch onto `main` before requesting review.
2. Describe the observable behavior, the tests performed and any known limitations.
3. Unit tests, lint and the debug build must pass locally (`testDebugUnitTest`, `lintDebug`, `assembleDebug`).
4. A visible feature must be verified on a device or emulator; a successful build alone is not enough.
