"""Generate the offline creator spell catalog from the bundled CC BY 4.0 SRDs."""
from collections import Counter
import json
import re
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / "app/src/main/assets"
SCHOOLS = "abjuration|conjuration|divination|enchantment|evocation|illusion|necromancy|transmutation"
CLASSES = "Bard|Cleric|Druid|Paladin|Ranger|Sorcerer|Warlock|Wizard"


def column_lines(page, edition):
    left, right = [], []
    raw = page["text"].split("\n")
    lower, upper = ((26, 58) if page["page"] < 114 else (75, 120)) if edition == "5.1" else (51, 77)
    peaks = Counter(m.end() for line in raw for m in re.finditer(r" {2,}(?=\S)", line)
                    if lower <= m.end() <= upper)
    boundary = peaks.most_common(1)[0][0] if peaks else upper
    for line in raw:
        # Split before replacing PDF control sequences, which change column widths.
        if len(line) > boundary and (line[boundary-1:boundary].isspace() or line[boundary:boundary+1].isspace()):
            a, b = line[:boundary], line[boundary:]
        else:
            a, b = line, ""
        for col, cell in ((left, a), (right, b)):
            cell = cell.replace("\t\r \xa0", " ").replace("\xad‐‑", "-").replace("\xad", "")
            cell = re.sub(r"\s+", " ", cell).strip()
            if cell and not re.search(r"^\d*\s*System Reference Document", cell):
                col.append((page["page"], cell))
    return left + right


def descriptions(pages, edition):
    start, stop = (114, 194) if edition == "5.1" else (107, 175)
    lines = [item for p in pages if start <= p["page"] <= stop for item in column_lines(p, edition)]
    patterns = {
        "5.1": rf"(?:(\d)(?:st|nd|rd|th).*level\s+({SCHOOLS})|({SCHOOLS})\s+cantrip)(?:\s*\(ritual\))?",
        "5.2.1": rf"(?:Level (\d) ({SCHOOLS})|({SCHOOLS}) Cantrip)\s*\(([^)]+)\)",
    }
    starts = []
    for i, (page, line) in enumerate(lines):
        next_line = i + 1
        if edition == "5.2.1" and re.match(r"^(?:Level \d|\w+ Cantrip)", line) and "(" in line and ")" not in line:
            line += " " + lines[next_line][1]
            next_line += 1
        match = re.fullmatch(patterns[edition], line, re.I)
        if i and match and next_line < len(lines) and lines[next_line][1].startswith("Casting Time:"):
            starts.append((i, next_line, page, match))
    records = {}
    for j, (i, first, page, match) in enumerate(starts):
        end = starts[j + 1][0] - 1 if j + 1 < len(starts) else len(lines)
        name = lines[i - 1][1]
        level = int(match[1] or "0")
        entries = [v for _, v in lines[first:end]][:34]
        tags = {}
        desc = []
        for line in entries:
            if any(line.startswith(k + ":") for k in ("Casting Time", "Range", "Components", "Duration")):
                k, v = line.split(":", 1)
                tags[k] = v.strip()
            elif "Duration" in tags:
                if line.startswith(("At Higher Levels.", "Using a Higher-Level", "Cantrip Upgrade.")):
                    break
                desc.append(line)
                if len(" ".join(desc)) >= 380:
                    break
        if not desc or "Duration" not in tags:
            continue
        description = re.sub(r"(?<=\w)- (?=[a-z])", "", " ".join(desc))
        if len(description) > 400:
            description = description[:400].rsplit(" ", 1)[0].rstrip(".,;:") + "…"
        elif end > i + len(entries) + 1:
            description += "…"
        if name == "Spell Descriptions" or not name[0].isupper():
            continue
        cast = tags.get("Casting Time", "")
        duration = tags["Duration"]
        records[(name.casefold(), level)] = {
            "name": name, "level": level, "page": page,
            "casting": cast, "range": tags.get("Range", ""), "duration": duration,
            "ritual": "ritual" in (cast + " " + match[0]).lower(),
            "concentration": duration.lower().startswith("concentration"),
            "summary": description,
            "classes": [c.strip() for c in match[4].split(",")] if edition == "5.2.1" else [],
        }
    return records


def old_class_lists(pages):
    spell_classes = {}
    clazz = None
    level = None
    for p in pages[104:114]:
        for _, line in column_lines(p, "5.1"):
            header = re.fullmatch(f"({CLASSES}) Spells", line)
            if header:
                clazz, level = header[1], None
                continue
            if line == "Spell Descriptions":
                return spell_classes
            heading = re.fullmatch(r"(\d)(?:st|nd|rd|th) Level", line)
            if heading or line == "Cantrips (0 Level)":
                level = int(heading[1]) if heading else 0
            elif clazz and level is not None and line != "Spell Lists":
                spell_classes.setdefault((line.casefold(), level), set()).add(clazz)
    return spell_classes


def generate(edition):
    root = ASSETS / "compendium" / edition
    pages = json.loads((root / "pages.json").read_text())["pages"]
    attribution = json.loads((root / "index.json").read_text())["attribution"]
    records = descriptions(pages, edition)
    if edition == "5.1":
        lists = old_class_lists(pages)

        for key, classes in lists.items():
            canonical = (key[0].replace("’", "'"), key[1])
            matched = next((r for k, r in records.items() if (k[0].replace("’", "'"), k[1]) == canonical), None)
            if matched:
                matched["classes"] = sorted(set(matched["classes"]) | classes)
    subset = [r for r in records.values() if r["classes"]]
    print(edition, len(records), len(subset))
    path = ASSETS / "creator"
    path.mkdir(exist_ok=True)
    (path / f"spells-{edition}.json").write_text(json.dumps({
        "license": "CC-BY-4.0", "attribution": attribution,
        "spells": sorted(subset, key=lambda x: (x["level"], x["name"].casefold())),
    }, ensure_ascii=False, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    for version in ("5.1", "5.2.1"):
        generate(version)
