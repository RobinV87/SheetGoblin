#!/usr/bin/env python3
"""Extract official CC SRDs into offline page records. Not a mechanics parser."""
import argparse
import hashlib
import json
import pathlib
import subprocess
import tempfile
import urllib.request

SOURCES = {
    "5.1": ("https://media.dndbeyond.com/compendium-images/srd/5.1/SRD_CC_v5.1.pdf", 403),
    "5.2.1": ("https://media.dndbeyond.com/compendium-images/srd/5.2/SRD_CC_v5.2.1.pdf", 364),
}
ROOT = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/compendium"

def digest(data):
    return hashlib.sha256(data).hexdigest()

def extract(pdf, count):
    if not pdf.startswith(b"%PDF-"):
        raise ValueError("Not a PDF")
    with tempfile.TemporaryDirectory() as tmp:
        path = pathlib.Path(tmp) / "source.pdf"
        path.write_bytes(pdf)
        raw = subprocess.check_output(["pdftotext", "-layout", "-enc", "UTF-8", str(path), "-"]).decode("utf-8")
    pages = raw.split("\f")
    if pages[-1] == "":
        pages.pop()
    if len(pages) != count or any(not p.strip() for p in pages):
        raise ValueError("Page coverage mismatch")
    if "Creative Commons" not in pages[0]:
        raise ValueError("Missing Creative Commons notice")
    return pages

def build(edition, pdf, expected_hash=None):
    url, count = SOURCES[edition]
    sha = digest(pdf)
    if expected_hash and sha != expected_hash:
        raise ValueError("Source checksum mismatch")
    pages = extract(pdf, count)
    return {
        "schema": 1, "edition": edition, "source": url,
        "sourceSha256": sha, "license": "CC-BY-4.0",
        "pageCount": count, "mechanicsComplete": False,
        "extraction": "pdftotext -layout; text extraction changes layout",
        "pages": [{"page": i, "text": p, "sha256": digest(p.encode("utf-8"))}
                  for i, p in enumerate(pages, 1)],
    }

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source-dir", type=pathlib.Path)
    parser.add_argument("--output", type=pathlib.Path, default=ROOT)
    parser.add_argument("--lock", type=pathlib.Path, required=True)
    parser.add_argument("--initialize-lock", action="store_true")
    args = parser.parse_args()
    if args.initialize_lock and args.lock.exists():
        raise ValueError("Refusing to overwrite existing source lock")
    lock = {} if args.initialize_lock else json.loads(args.lock.read_text())
    packs = {}
    for edition, (url, _) in SOURCES.items():
        if args.source_dir:
            pdf = (args.source_dir / (edition + ".pdf")).read_bytes()
        else:
            with urllib.request.urlopen(url, timeout=90) as response:
                pdf = response.read(32 * 1024 * 1024 + 1)
        if len(pdf) > 32 * 1024 * 1024:
            raise ValueError("PDF exceeds size limit")
        pack = build(edition, pdf, None if args.initialize_lock else lock[edition])
        packs[edition] = pack
    for edition, pack in packs.items():
        dest = args.output / edition
        dest.mkdir(parents=True, exist_ok=True)
        (dest / "pages.json").write_text(json.dumps(pack, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
    if args.initialize_lock:
        args.lock.write_text(json.dumps({e: p["sourceSha256"] for e,p in packs.items()}, indent=2) + "\n")
    print(json.dumps({e: {"pages": p["pageCount"], "sha256": p["sourceSha256"], "mechanicsComplete": False} for e,p in packs.items()}, indent=2))

if __name__ == "__main__":
    main()
