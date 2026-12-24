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
VERSION="${GITHUB_REF_NAME#v}"
APK_LINK="Prisme-${VERSION}.apk"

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
# Keep a single versioned APK in the repository: fdroidserver rejects duplicates
# with the same package name/versionCode, and Orion resolves versioned .apk links.
find "$FDROID_DIR/repo" -maxdepth 1 -type f \( -name 'Prisme-*.apk' -o -name 'app-release.apk' \) -delete
cp "$APK" "$FDROID_DIR/repo/$APK_LINK"

# config.yml reste non suivi : il contient les mots de passe.
printf 'config.yml\n' > "$FDROID_DIR/.gitignore"
cat > "$FDROID_DIR/config.yml" <<EOF
repo_url: $REPO_URL
repo_name: Prisme
repo_description: >-
  Prisme — privacy-first camera for Pixel 9 on GrapheneOS. Author: Lucafeine.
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

# Add metadata and an absolute APK link to both landing pages so Orion Store
# (WEB/Orbit import, with or without trailing slash) resolves and downloads the
# latest release correctly.
ICON_URL="https://raw.githubusercontent.com/spitzerl/prisme-camera/main/docs/icon.png"
APK_URL="${REPO_URL}/${APK_LINK}"
python3 - "$FDROID_DIR/repo/index.html" "$APK_URL" "$VERSION" "$ICON_URL" <<'PYPAGE'
import sys
path, apk_url, version, icon_url = sys.argv[1:5]
html = open(path, encoding="utf-8").read()
meta = (
    f'<meta name="author" content="Lucafeine">\n'
    f'<meta property="og:image" content="{icon_url}">\n'
)
if 'name="author"' not in html:
    html = html.replace("</head>", meta + "</head>", 1)
link = f'<p><a href="{apk_url}">Download Prisme {version} (APK)</a></p>\n'
if apk_url not in html:
    marker = '<div id="intro">'
    if marker in html:
        html = html.replace(marker, marker + "\n" + link, 1)
    else:
        html = html.replace("</body>", link + "</body>", 1)
open(path, "w", encoding="utf-8").write(html)
PYPAGE

cat > "$WORK/index.html" <<EOF
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Prisme</title>
  <meta name="description" content="Privacy-first Android camera for Pixel 9 on GrapheneOS. Author: Lucafeine.">
  <meta name="author" content="Lucafeine">
  <meta property="og:title" content="Prisme">
  <meta property="og:description" content="Privacy-first Android camera for Pixel 9 on GrapheneOS.">
  <meta property="og:image" content="$ICON_URL">
  <link rel="icon" href="https://raw.githubusercontent.com/spitzerl/prisme-camera/main/docs/icon.png">
</head>
<body>
  <h1>Prisme</h1>
  <p>Privacy-first Android camera for Pixel 9 on GrapheneOS, by Lucafeine.</p>
  <p><a href="$APK_URL">Download Prisme $VERSION (APK)</a></p>
  <p><a href="$REPO_URL">F-Droid repository</a> · <a href="https://github.com/spitzerl/prisme-camera/releases/tag/$GITHUB_REF_NAME">GitHub release</a></p>
</body>
</html>
EOF

git -C "$WORK" config user.name "github-actions[bot]"
git -C "$WORK" config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git -C "$WORK" add fdroid index.html
if git -C "$WORK" diff --cached --quiet; then
  echo "Dépôt F-Droid déjà à jour."
else
  git -C "$WORK" commit -m "fdroid: publier Prisme $GITHUB_REF_NAME"
  git -C "$WORK" push origin HEAD:gh-pages
fi
