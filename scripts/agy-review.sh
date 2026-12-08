#!/usr/bin/env bash
# Local review (no PR needed). Usage: ./scripts/agy-review.sh [BASE_BRANCH]
set -euo pipefail
BASE="${1:-main}"
mkdir -p .review

# Everything since the branch split from BASE: committed + staged + unstaged + new untracked files
{
  git diff "$(git merge-base "$BASE" HEAD)"
  git ls-files --others --exclude-standard -z -- . ':(exclude).review' \
    | while IFS= read -r -d '' f; do git diff --no-index -- /dev/null "$f" || true; done
} > .review/diff.patch
[ -s .review/diff.patch ] || { echo '{"reviewed_by":"Antigravity","result":{"verdict":"approve","issues":[]}}'; exit 0; }

cat > .review/schema.json <<'EOF'
{"type":"object","required":["verdict","issues"],
 "properties":{"verdict":{"enum":["approve","request_changes"]},
  "issues":{"type":"array","items":{"type":"object","required":["file","severity","message"],
   "properties":{"file":{"type":"string"},"line":{"type":"integer"},
    "severity":{"enum":["blocker","major","minor"]},"message":{"type":"string"}}}}}}
EOF

agy -p "You are a senior Android code reviewer. Do NOT edit any files.
Review the diff in .review/diff.patch (read surrounding source files if needed).
Check: correctness, lifecycle/coroutine leaks, main-thread work, Compose recomposition,
null-safety, security (exported components, secrets), tests. Only report real issues.
For each issue: 'file' = repo-relative path; 'line' = line number in the NEW version of the file." \
  --model "${AGY_MODEL:-Gemini 4 Hydrogen (High)}" \
  --sandbox \
  --json-schema .review/schema.json \
  --output-format json \
  --print-timeout 10m \
  | tee .review/raw.json \
  | jq '{reviewed_by: "Antigravity", result: .structured_output}'
