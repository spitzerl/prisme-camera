#!/usr/bin/env bash
# Publie un APK release signé dans le dépôt F-Droid auto-hébergé sur la
# branche gh-pages. À exécuter depuis le dépôt Git de l'application.
#
# Variables attendues :
#   GITHUB_REF_NAME             tag de la release (ex. v0.3.0)
#   PRISME_KEYSTORE_PATH        chemin du keystore (même clé que l'APK)
#   PRISME_KEYSTORE_PASSWORD    mot de passe du keystore
#   PRISME_KEY_ALIAS            alias de la clé
#   PRISME_KEY_PASSWORD         mot de passe de la clé
#   ANDROID_HOME                chemin du SDK Android (pour aapt/apksigner)
set -euo pipefail

APK="${1:?usage: publish-fdroid.sh <chemin-apk> [metadata.yml]}"
METADATA_SRC="${2:-fdroid/metadata/dev.spitzerl.prisme.yml}"
REPO_URL="https://spitzerl.github.io/prisme-camera/fdroid/repo"

: "${GITHUB_REF_NAME:?}"
: "${PRISME_KEYSTORE_PATH:?}"
: "${PRISME_KEYSTORE_PASSWORD:?}"
: "${PRISME_KEY_ALIAS:?}"
: "${PRISME_KEY_PASSWORD:?}"

command -v fdroid >/dev/null || {
  echo "fdroidserver introuvable : installez-le (apt-get install fdroidserver)" >&2
  exit 1
}
[ -f "$APK" ] || { echo "APK introuvable : $APK" >&2; exit 1; }
[ -f "$METADATA_SRC" ] || { echo "Métadonnées introuvables : $METADATA_SRC" >&2; exit 1; }

WORK="${RUNNER_TEMP:-/tmp}/prisme-fdroid-pages-$$"
trap 'git worktree remove --force "$WORK" >/dev/null 2>&1 || rm -rf "$WORK"' EXIT

if git ls-remote --exit-code --heads origin gh-pages >/dev/null 2>&1; then
  git fetch origin gh-pages >/dev/null
  git worktree add --detach "$WORK" FETCH_HEAD >/dev/null
else
  git worktree add --detach "$WORK" HEAD >/dev/null
  git -C "$WORK" checkout --orphan gh-pages >/dev/null
  git -C "$WORK" rm -rf --cached . >/dev/null
  find "$WORK" -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
fi

FDROID_DIR="$WORK/fdroid"
mkdir -p "$FDROID_DIR/repo" "$FDROID_DIR/metadata"

cp "$METADATA_SRC" "$FDROID_DIR/metadata/dev.spitzerl.prisme.yml"
cp "$APK" "$FDROID_DIR/repo/"

# config.yml reste non suivi : il contient les mots de passe.
printf 'config.yml\n' > "$FDROID_DIR/.gitignore"
cat > "$FDROID_DIR/config.yml" <<EOF
repo_url: $REPO_URL
repo_name: Prisme (dépôt officieux)
repo_description: >-
  Dépôt F-Droid auto-hébergé de Prisme, appareil photo privé pour GrapheneOS.
repo_keyalias: $PRISME_KEY_ALIAS
keystore: $PRISME_KEYSTORE_PATH
keystorepass: $PRISME_KEYSTORE_PASSWORD
keyalias: $PRISME_KEY_ALIAS
keypass: $PRISME_KEY_PASSWORD
repo_keydname: CN=Prisme, O=Prisme, C=FR
archive_older: 0
sdk_path: ${ANDROID_HOME:-/usr/local/lib/android/sdk}
EOF
chmod 600 "$FDROID_DIR/config.yml"

(cd "$FDROID_DIR" && fdroid update)

git -C "$WORK" config user.name "github-actions[bot]"
git -C "$WORK" config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git -C "$WORK" add fdroid
if git -C "$WORK" diff --cached --quiet; then
  echo "Dépôt F-Droid déjà à jour."
else
  git -C "$WORK" commit -m "fdroid: publier Prisme $GITHUB_REF_NAME"
  git -C "$WORK" push origin HEAD:gh-pages
fi
