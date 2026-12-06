# Native beta release

The native app uses application ID com.sheetgoblin. It is not an in-place upgrade of the original nl.rsecure.charactercreator app. Export a full backup from the original before importing into native.

## One-time signing setup

Generate a dedicated key locally (not in GitHub or chat):

```bash
keytool -genkeypair -keystore sheetgoblin.jks -alias sheetgoblin -keyalg RSA -keysize 3072 -validity 10000
base64 -w0 sheetgoblin.jks
```

Store the keystore and passwords securely offline. Add repository Actions secrets SHEETGOBLIN_KEYSTORE_BASE64, SHEETGOBLIN_STORE_PASSWORD, SHEETGOBLIN_KEY_ALIAS and SHEETGOBLIN_KEY_PASSWORD. Keep the existing GOBLINENGINE_TOKEN. Never commit signing material. Do not reuse another app's key without a deliberate signing policy.

## Release

Run SheetGoblin native beta release from main, with a unique beta version and increasing version code (first: 0.1.0-beta.1 / 40). The workflow tests and builds with GoblinEngine, verifies the APK signature and creates a draft prerelease with APK, ZIP, checksum and release metadata. Review and publish manually only after testing.

Test fresh install, legacy backup import, character editing, combat, inventory, spells, journal, ZIP backup/restore and an upgrade over a prior release signed with the same key. Debug previews use a different signing key; export their data before replacing them. Do not uninstall without a verified backup.

Version codes must increase manually. The workflow does not yet enforce monotonicity against earlier releases. In-app update discovery and installation are not implemented. Audit legacy assets and dependency redistribution terms before public distribution.
