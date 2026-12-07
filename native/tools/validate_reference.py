import json
from ingest_srd import ROOT, SOURCES, digest
from pathlib import Path

def validate(pack, edition, lock):
    url, count = SOURCES[edition]
    assert pack["edition"] == edition
    assert pack["source"] == url
    assert pack["sourceSha256"] == lock[edition]
    assert pack["license"] == "CC-BY-4.0"
    assert pack["pageCount"] == count
    assert len(pack["pages"]) == count
    for i, page in enumerate(pack["pages"], 1):
        assert page["page"] == i
        assert page["text"].strip()
        assert digest(page["text"].encode("utf-8")) == page["sha256"]
    assert "Creative Commons" in pack["pages"][0]["text"]
    assert pack["mechanicsComplete"] is False

if __name__ == "__main__":
    lock = json.loads(Path(__file__).with_name("srd-lock.json").read_text())
    for edition in SOURCES:
        validate(json.loads((ROOT / edition / "pages.json").read_text()), edition, lock)
        print(edition, "validated")
