#!/usr/bin/env bash
# Review a GitHub PR with Antigravity and post the findings as inline PR comments.
# Usage: ./scripts/agy-pr-review.sh [PR_NUMBER]   (default: the PR of the current branch)
# Env:   AGY_MODEL (model name), AGY_REVIEW_DRY_RUN=1 (print the review, post nothing)
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

PR="${1:-$(gh pr view --json number -q .number)}"
REPO="$(gh repo view --json nameWithOwner -q .nameWithOwner)"
HEAD_SHA="$(gh pr view "$PR" --json headRefOid -q .headRefOid)"
OUT=".review/pr-$PR"
mkdir -p "$OUT"

# Only the PR's own changes, never local uncommitted files.
gh pr diff "$PR" > "$OUT/diff.patch"
if [ ! -s "$OUT/diff.patch" ]; then
  echo "PR #$PR has no changes; nothing to review."
  echo '{"reviewed_by":"Antigravity","result":{"verdict":"approve","issues":[]}}'
  exit 0
fi

# Lines on the new side that GitHub accepts inline comments on ("path:line").
awk '
  /^\+\+\+ / { path = substr($2, 1, 2) == "b/" ? substr($2, 3) : $2; next }
  /^--- /    { next }
  /^@@ /     { split($3, a, ","); line = substr(a[1], 2) + 0; next }
  /^diff /   { line = 0; next }
  line && /^[ +]/ { print path ":" line; line++ ; next }
' "$OUT/diff.patch" > "$OUT/commentable.txt"

cat > "$OUT/schema.json" <<'EOF'
{"type":"object","required":["verdict","issues"],
 "properties":{"verdict":{"enum":["approve","request_changes"]},
  "issues":{"type":"array","items":{"type":"object","required":["file","severity","message"],
   "properties":{"file":{"type":"string"},"line":{"type":"integer"},
    "severity":{"enum":["blocker","major","minor"]},"message":{"type":"string"}}}}}}
EOF

# Review the PR head: the working tree may be on another branch, so point agy at the diff
# and tell it which commit the diff applies to.
agy -p "You are a senior Android code reviewer. Do NOT edit any files.
Review the pull request diff in $OUT/diff.patch (PR #$PR, head commit $HEAD_SHA).
Read surrounding source files if needed, but trust the diff over the working tree if they differ.
Check: correctness, lifecycle/coroutine leaks, main-thread work, Compose recomposition,
null-safety, security (exported components, secrets), tests. Only report real issues.
For each issue: 'file' = repo-relative path; 'line' = line number in the NEW version of the file." \
  --model "${AGY_MODEL:-Gemini 4 Hydrogen (High)}" \
  --sandbox \
  --json-schema "$OUT/schema.json" \
  --output-format json \
  --print-timeout 10m > "$OUT/raw.json"

RESULT="$(jq -e '.structured_output' "$OUT/raw.json")" || {
  echo "Antigravity returned no structured review; see $OUT/raw.json" >&2
  exit 1
}

# Inline comments for issues on commentable lines; the rest go in the review body.
jq --rawfile ok "$OUT/commentable.txt" --arg sha "$HEAD_SHA" '
  ($ok | split("\n") | map(select(. != "")) | INDEX(.)) as $valid
  | def fmt: "**[Antigravity · \(.severity)]** \(.message)";
  ([.issues[] | select(.line != null and $valid["\(.file):\(.line)"] != null)]) as $inline
  | ([.issues[] | select(.line == null or $valid["\(.file):\(.line)"] == null)]) as $other
  | {
      commit_id: $sha,
      event: "COMMENT",
      body: (
        "### Antigravity review: \(if .verdict == "approve" then "approve" else "changes requested" end)\n\n"
        + "\(.issues | length) issue(s): \([.issues[] | select(.severity=="blocker")] | length) blocker, "
        + "\([.issues[] | select(.severity=="major")] | length) major, "
        + "\([.issues[] | select(.severity=="minor")] | length) minor."
        + (if ($other | length) > 0
           then "\n\nNot on a changed line:\n" + ($other | map("- `\(.file)\(if .line then ":\(.line)" else "" end)`: " + fmt) | join("\n"))
           else "" end)
      ),
      comments: ($inline | map({path: .file, line: .line, side: "RIGHT", body: fmt}))
    }
' <<<"$RESULT" > "$OUT/review.json"

if [ "${AGY_REVIEW_DRY_RUN:-0}" = 1 ]; then
  echo "Dry run: review for PR #$PR written to $OUT/review.json (not posted)"
else
  URL="$(gh api "repos/$REPO/pulls/$PR/reviews" --method POST --input "$OUT/review.json" -q .html_url)"
  echo "Posted Antigravity review with $(jq '.comments | length' "$OUT/review.json") inline comment(s) to PR #$PR: $URL"
fi
jq '{reviewed_by: "Antigravity", result: .}' <<<"$RESULT"
