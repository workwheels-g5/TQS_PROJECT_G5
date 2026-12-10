#!/usr/bin/env bash
# Generates the PDFs of the two reports (Product Specification and QA Manual) as they were at a git ref.
#
#   docs/scripts/build-report-pdfs.sh <git-ref> <output-dir>
#   docs/scripts/build-report-pdfs.sh iter4 /tmp/iter4
#
# The Markdown is rendered by the GitHub API (same look as on GitHub) and printed to PDF with the Chromium
# installed for the E2E tests. Needs: gh (logged in), node, and `npm ci && npx playwright install chromium` in e2e/.
set -euo pipefail

ref="${1:?usage: $0 <git-ref> <output-dir>}"
out="${2:?usage: $0 <git-ref> <output-dir>}"
root="$(git rev-parse --show-toplevel)"
repo="$(gh repo view --json nameWithOwner -q .nameWithOwner)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$out"

commit="$(git rev-parse --short "$ref^{commit}")"
date="$(git log -1 --format=%cs "$ref^{commit}")"

render() { # <markdown path in the repo> <pdf name> <title>
    local html="$work/$2.html"
    git show "$ref:$1" > "$work/$2.md"
    {
        printf '<!DOCTYPE html><html lang="pt"><head><meta charset="utf-8"><title>%s</title>' "$3"
        printf '<style>%s</style></head><body>' "$(cat "$root/docs/scripts/report.css")"
        printf '<p class="ref">%s · %s · %s</p>' "$ref" "$commit" "$date"
        gh api markdown -f mode=gfm -f context="$repo" -F text=@"$work/$2.md"
        printf '</body></html>'
    } > "$html"
    node "$root/docs/scripts/html-to-pdf.mjs" "$html" "$out/$2.pdf"
    echo "$out/$2.pdf"
}

render docs/product-specification/product-specification.md WorkWheels_Product_Specification \
    "WorkWheels — Product Specification"
if git cat-file -e "$ref:docs/qa-manual/qa-manual.md" 2>/dev/null; then
    render docs/qa-manual/qa-manual.md WorkWheels_QA_Manual "WorkWheels — QA Manual"
fi
