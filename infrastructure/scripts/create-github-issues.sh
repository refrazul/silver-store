#!/usr/bin/env bash
# Crea etiquetas, milestones (épicas) e issues a partir de docs/backlog/issues.tsv.
# Requiere GitHub CLI autenticado (gh auth login) y ejecutarse dentro del repositorio.
# Por defecto omite las historias con status "done"; usa --all para crearlas todas.
set -euo pipefail
cd "$(dirname "$0")/../.."
ALL="${1:-}"

for label in P0:b60205 P1:d93f0b P2:fbca04 user-story:0e8a16; do
  gh label create "${label%%:*}" --color "${label##*:}" --force >/dev/null
done

tail -n +2 docs/backlog/issues.tsv | cut -f2 | sort -u | while read -r epic; do
  gh api "repos/{owner}/{repo}/milestones" -f title="$epic" >/dev/null 2>&1 || true
done

tail -n +2 docs/backlog/issues.tsv | while IFS=$'\t' read -r id epic title priority status; do
  [[ "$status" == "done" && "$ALL" != "--all" ]] && continue
  body="Historia **$id** — épica *$epic*. Estado en el repositorio: \`$status\`.

Criterios de aceptación: ver \`docs/backlog/README.md\` (sección $id)."
  gh issue create --title "$id · $title" --body "$body" --label "$priority" --label user-story --milestone "$epic"
done
