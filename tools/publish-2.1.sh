#!/usr/bin/env bash
set -euo pipefail
repo=theworstdrug/Homestead
tag=v2.1.0
test "$(gh release view "$tag" -R "$repo" --json isDraft -q .isDraft)" = true
gh release view "$tag" -R "$repo" --json assets -q '.assets[].name' | grep -Fx Relay-4.zip
cert=$(apksigner verify --min-sdk-version 22 --print-certs homestead.apk)
grep -Fx 'Signer #1 certificate SHA-256 digest: 7c22c3705d03255e52c6b2adad22c8e0aaf240cf47573fb77f043c3c3622ccc1' <<<"$cert"
aapt dump badging homestead.apk | grep "^package: name='com.homestead.launcher' versionCode='76' versionName='2.1.0'"
gh release upload "$tag" homestead.apk -R "$repo" --clobber
gh release edit "$tag" -R "$repo" --draft=false --latest
