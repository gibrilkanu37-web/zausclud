#!/bin/bash
# Puts a call with the given id on the test line (branch test-call). The real line is phone/call.json on main.
set -e
URL=$(git remote get-url origin)
AUTH=$(git config --get http.https://github.com/.extraheader || true)
D=$(mktemp -d)
printf '{"id": "%s", "at": "%s"}\n' "$1" "$(date -u +%Y-%m-%dT%H:%M:%SZ)" > "$D/call.json"
cd "$D"
git init -q -b test-call
git config user.name test
git config user.email test@users.noreply.github.com
[ -n "$AUTH" ] && git config http.https://github.com/.extraheader "$AUTH"
git add call.json
git commit -qm "Test call"
git push -qf "$URL" test-call
