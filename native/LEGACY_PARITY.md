# Legacy parity audit

Source: RobinV87/dnd-character-creator-android app/src/main/assets and SheetGoblin native/app/src/main/java/com/sheetgoblin. Static inspection, not device verification.

| Legacy source | Native target | Gap |
|---|---|---|
| characterCreator.js | CharacterEditor.kt | Guided wizard, persistent drafts, random generation, rolled scores, multiclass/subclass, ASI/feats, class choices, starting equipment, spell selection and calculated slots |
| characterSheetView.js | CombatDashboard.kt, CharacterEditor.kt | Integrated sheet, catalogs, advancement and feature editing |
| classRules.js, classSpells.js | CharacterEditor.kt, SpellbookScreen.kt | Class saves, features, class-specific spell rules |
| combatPlay.js, combatResources.js | CombatDashboard.kt, SpellbookScreen.kt | Active effects, concentration rounds, target effects, after-roll resources, undo and dice resources |
| inventoryStorage.js, equipmentLoadouts.js | InventoryScreen.kt | Partial stack moves, known bags, loadouts, storage lifecycle and equipment parity |
| downtime.js | none identified | Downtime projects and estimates |
| statBreakdowns.js | CombatDashboard.kt | AC, attack and spell DC source breakdowns |
| characterTransfer.js | Storage.kt, MainActivity.kt | Single-character transfer and PDF export; verify full legacy round trip |
| native JournalScreen.kt, CampaignNotebook.kt | retain | Expanded notebook and XP tracking |
| native Room and GoblinEngine | retain | Local persistence and portable backup |

## Implementation order
1. P0: establish legacy fixture tests and safe migration/round trip. Preserve unknown fields; validate backup restore and update.
2. P1: ruleset-aware guided character creator, drafts, multiclass, subclass, feats, equipment and spells. Use legacy behavior as specification, not blindly copied catalogs.
3. P1: dedicated character sheet with calculated stats and advancement choices.
4. P1: licensed searchable content catalogs, provenance and attribution. Audit existing public legacy assets separately; SRD 5.1 and 5.2.1 are CC BY 4.0, but not all published content is included. https://www.dndbeyond.com/srd
5. P2: combat effects, concentration, resource dice and undo; inventory loadouts and partial transfers; downtime.
6. P2: PDF and single-character sharing, device usability and regression tests.

## Release gate
Do not call native 1.0 ready until representative legacy characters can be created, imported, played, leveled, backed up and restored without silent loss. Verify signed upgrade preserves data. No automatic edition conversion. No public catalog redistribution until provenance is checked. Keep beta available for testing, not as a feature-complete replacement.

## Scope
Static review of eleven legacy modules and eight native modules. No exhaustive catalog license review, runtime tests or complete repository inventory performed. Gaps are findings from inspected modules, not proof of absence across all branches.

## Creator parity pass
- The native wizard now uses separately generated spell indexes from the bundled SRD 5.1 and 5.2.1, with source-page references and excerpts. Rebuild them with `python native/tools/build_creator_spells.py`. The assets contain excerpts, not a fully validated mechanics implementation.
- Guided starting equipment uses independent 2014 choices and 2024 packages, or manual entry. Names, quantities, gold, and supported attack and armor data transfer to the saved sheet.
- Preset backgrounds grant the skills, tools and origin feat from the selected edition; custom backgrounds remain available. 5.1 publishes only Acolyte as a complete background in the SRD; 5.2.1 publishes Acolyte, Criminal, Sage and Soldier. The legacy commercial/third-party catalogs are not copied.
- Remaining gaps include specialist class choices/automation, full multiclass proficiency parity, complete subclass rules, exact spell restrictions for 2014 Eldritch Knight and Arcane Trickster, comprehensive item stats and optional legacy source material. Test the wizard and signed upgrade on a phone before replacing the original app.
