#!/usr/bin/env bash
# Pushes everything in out/ to the copycopy-build branch.
set -e
cd out
rm -rf .git
git init -q -b ${BRANCH:-copycopy-build}
git config user.name ci
git config user.email ci@localhost
git add -A
git commit -q -m "build ${GITHUB_SHA}"
git push -q -f "https://x-access-token:${TOKEN}@github.com/${GITHUB_REPOSITORY}.git" ${BRANCH:-copycopy-build}
