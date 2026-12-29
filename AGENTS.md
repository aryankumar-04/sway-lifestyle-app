# Sway — Agent & Contributor Rules

## Mandatory Pre-Push Check
- **Before every `git push`**, run:
  ```sh
  sh scripts/check-secrets.sh
  ```
- Keep the Git pre-push hook enabled locally:
  ```sh
  git config core.hooksPath .githooks
  ```
- Never bypass the pre-push hook (do not use `--no-verify`).

## Security & Git Hygiene
- Never commit API keys, tokens, passwords, keystores (`.jks`, `.keystore`), `.env` files, `google-services.json`, `local.properties`, APKs/AABs, or personal file paths.
- Never rewrite Git history or force-push (`git push --force`) without explicit owner approval.
- Never ask for or paste keystore passwords into chat or logs.

## Android Build Rules
- Keep `SCHEDULE_EXACT_ALARM`; do not add `USE_EXACT_ALARM`, `INTERNET`, or unused permissions (`CAMERA`, `RECORD_AUDIO`).
- Do not modify `signingConfigs` in `app/build.gradle.kts`.
- Keep Android SDK, Gradle cache, and temp files off `C:\` (use `E:\`); keep project and build outputs on `D:\`.
