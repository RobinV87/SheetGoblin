# SRD origin acceptance matrix

Sources: bundled compendium/5.1/pages.json pp. 3–7 and compendium/5.2.1/pages.json pp. 84–87, Wizards of the Coast, CC BY 4.0. Rules paraphrased. Scope is player character sheet, not a virtual tabletop. No row is certified complete until relevant regression and device checks pass.

Status: I = implementation present, P = partial, M = manual reference only, O = outstanding. Test names are existing or newly added suites, not a claim that all assertions cover the row.

## 2014 (5.1)

| Race / trait | Page | Status / implementation | Remaining / tests |
|---|---|---|---|
| All: age, alignment | 3–7 | M, source reference | Individual age and alignment guidance |
| All: ability increases, size, speed, languages, darkvision where applicable | 3–7 | I, OriginRules, OriginChoices, OriginTraits | Exhaustive combinations and language validation; OriginRulesTest |
| Hill Dwarf: heavy armor speed exception | 3 | O | Speed calculation |
| Dwarven Resilience | 3 | P, OriginCombat | All roll paths; OriginCompletionTest |
| Dwarven Combat Training | 3 | I, OriginBenefits | All weapon paths |
| Tool Proficiency | 3 | I, OriginChoices | Tool checks |
| Stonecunning | 3 | M | Contextual double proficiency |
| Dwarven Toughness | 4 | I, OriginRules, LevelRules | Level regression |
| High Elf: Keen Senses | 4 | I, OriginRules | Skill roll coverage |
| Fey Ancestry, Trance | 4 | P, OriginCombat, OriginBenefits | Explicit magical sleep blocked; rest context pending |
| Elf Weapon Training | 4 | I, OriginBenefits | Weapon path coverage |
| Cantrip, Extra Language | 4 | P, OriginMagic, OriginChoices | Wizard list validation |
| Lightfoot Halfling: Lucky, Brave | 4 | P, SheetOverview, OriginCombat | Optional reroll on sheet, initiative and inventory attack rolls; Android device check pending |
| Halfling Nimbleness, Naturally Stealthy | 5 | M | Movement/hide guidance |
| Human: extra language | 5 | I, OriginChoices | Language validation |
| Dragonborn: Draconic Ancestry, Breath Weapon, Damage Resistance | 5–6 | P, OriginTraits, OriginCombat, OriginActions | Shape/save/DC display and action context; OriginTraitsTest, OriginActionsTest |
| Rock Gnome: Gnome Cunning | 6 | P, OriginCombat | All save paths |
| Artificer's Lore | 6 | M | Contextual double proficiency |
| Tinker | 6 | P, OriginTraits, OriginBenefits | Device creation, cost, lifetime, dismantling |
| Half-Elf: Fey Ancestry | 7 | P, OriginCombat | Sleep immunity |
| Skill Versatility, extra language | 7 | I, OriginRules, OriginChoices | Duplicate and skill validation |
| Half-Orc: Menacing | 7 | I, OriginRules | Skill checks |
| Relentless Endurance | 7 | P, CombatDashboard | Trigger and death save reset |
| Savage Attacks | 7 | P, WeaponDamage, SheetOverview | 2014 Half-Orc melee weapon crit adds one die; player confirms attack type and critical hit. WeaponDamageTest; Android device check pending |
| Tiefling: Hellish Resistance | 7 | I, OriginCombat | Typed damage tests |
| Infernal Legacy | 7 | P, OriginMagic, OriginTraits | Casting effects and all level transitions; OriginMagicTest |

## 2024 (5.2.1)

| Species / trait | Page | Status / implementation | Remaining / tests |
|---|---|---|---|
| All: Humanoid, size, speed, darkvision where applicable | 84–86 | P, OriginRules | Explicit creature type, exhaustive combinations |
| Dragonborn: Draconic Ancestry, Damage Resistance | 84 | I, OriginTraits, OriginCombat | All colors tested |
| Breath Weapon | 84 | P, OriginActions, OriginTraits | Shape choice, attack replacement, target save context |
| Draconic Flight | 84 | P, OriginTimed | Round expiry and incapacitation entry supported; other incapacitating conditions and rest expiry pending |
| Dwarf: Dwarven Resilience | 84 | P, OriginCombat | All save paths |
| Dwarven Toughness | 84 | I, OriginRules, LevelRules | Level regression |
| Stonecunning | 84 | P, OriginTimed | Round expiry supported; stone context manually confirmed |
| Elf: Elven Lineage (Drow, High, Wood) | 84–85 | P, OriginMagic, OriginRules | High Elf cantrip replacement after long rest; spell effects |
| Fey Ancestry, Keen Senses, Trance | 85 | P, OriginCombat, OriginRules | Mental save contexts corrected; explicit magical sleep blocked; dashboard roll paths and rest duration pending |
| Gnome: Gnomish Cunning | 85 | P, OriginCombat | All save paths |
| Forest Gnome lineage | 85 | P, OriginMagic | Spell effects; free use and slot tests |
| Rock Gnome lineage | 85 | P, OriginMagic | Clockwork device creation, cap, expiry |
| Goliath: Cloud's Jaunt | 85 | P, OriginActions | Teleport context manual |
| Fire's Burn, Frost's Chill | 85 | P, OriginActions | Hit trigger, target state |
| Hill's Tumble | 85 | P, OriginActions | Target size and prone manual |
| Stone's Endurance | 85 | P, OriginCombat, CombatDashboard | Optional reaction spends one use and reduces damage before resistance and temporary HP; reaction availability is player-managed; Android device check pending |
| Storm's Thunder | 86 | P, OriginActions | Damage trigger, distance |
| Large Form, Powerful Build | 86 | P, OriginCombat, OriginTraits | Timed size/speed/STR checks implemented; carrying capacity and space validation pending |
| Halfling: Brave, Luck | 86 | P, SheetOverview, OriginCombat | Optional reroll on sheet, initiative and inventory attack rolls; death saves are manual; Android device check pending |
| Halfling Nimbleness, Naturally Stealthy | 86 | M | Movement/hide context |
| Human: Resourceful | 86 | P, CombatDashboard | Verify grant and implement inspiration spending |
| Skillful | 86 | I, OriginRules | Skill choice regression |
| Versatile | 86 | P, OriginFeats | All feat benefits below |
| Orc: Adrenaline Rush | 86 | P, OriginActions | Dash context; temp HP and spending tested in OriginActionsTest |
| Relentless Endurance | 86 | P, CombatDashboard | Trigger and death save reset |
| Tiefling: Fiendish Legacy (Abyssal, Chthonic, Infernal) | 86 | P, OriginMagic, OriginTraits | Spell effects and exhaustive unlock tests |
| Otherworldly Presence | 86 | I, OriginMagic | Shared ability regression |

## Origin feats (5.2.1 p.87)

| Feat / benefit | Status | Remaining |
|---|---|---|
| Alert: initiative proficiency | P | Dashboard roll and display apply PB; other paths need consistency |
| Alert: initiative swap | P | Manual ally confirmation and local initiative swap; shared combat roster and strict timing pending |
| Magic Initiate: two cantrips and level 1 spell | P | Creator selection and validation against pp.38,44,79; existing-character configuration panel added |
| Magic Initiate: ability, prepared spell, free use and slots | P | Spell records and free-use resource integrated; MagicInitiateTest; device tests pending |
| Magic Initiate: level-up replacement, repeatable different list | P | Primary spell replacement and distinct-list grants from advancement choices implemented; extra-list replacement and eligibility validation pending |
| Skilled: three skill/tool proficiencies | P | Creator selection and grants; SkilledTest; existing-character missing choices supported; additive grants tested; repeat grants from recorded advancement choices implemented; full tool catalog remains |
| Savage Attacker: two weapon dice rolls | P | Weapon UI and persisted spent flag implemented; manual next-turn and next-round reset; full turn tracking and device tests pending |

## Upgrade and verification gates

OriginUpgradeTest checks legacy passthrough, resource fields, spent uses, HP and idempotence. Existing missing choices must be requested, never invented. OriginMagic currently rebuilds generated spell records; unchanged generated spells now merge custom fields; changed spells and concentration identity remain open. Test execution is CI-dependent; Android device verification remains open. The matrix is a first-pass code audit, not a complete source-to-test proof. Phase 4B remains open.

## Final batch verification

OriginTimedTest and RepeatMagicTest added. Existing custom fields on unchanged generated spells are merged; no destructive migration is intended. Full migration regression, Android device checks, contextual History expertise, clockwork devices, High Elf cantrip replacement, inspiration spending, language/tool completeness, and all other open rows above remain outstanding. Repeatable grants currently require a native origin and recorded advancement choices; 2014 isolation and duplicate feat eligibility require further validation. No phase completion claim.
