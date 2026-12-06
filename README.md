# SheetGoblin

Offline-first Android tabletop character companion, migrated from [Character Creator](https://github.com/RobinV87/dnd-character-creator-android).

Run the **Import legacy application** workflow once to populate the source on the `migration/legacy` branch. Review the resulting changes before merging. The original repository is never modified. The new application ID is `com.sheetgoblin`, so existing installations remain intact; export a full character backup including journals before importing into SheetGoblin.

GoblinEngine is private. The migration configures its optional Maven dependency using `GOBLINENGINE_USER` and `GOBLINENGINE_TOKEN`, following FitGoblin's package integration. Runtime storage adaptation and Room migration remain separate tasks; dependency resolution alone does not constitute runtime integration.

Do not publish releases until bundled rules/assets have been audited for licensing, legacy imports tested, and signing configured.
