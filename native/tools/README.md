# Official SRD ingestion

Run the SRD source ingestion workflow to generate candidate page-level offline reference packs and a candidate source checksum lock. Review the extracted text and source hashes before committing the lock. Subsequent runs enforce the committed lock. No generated assets are automatically published or committed.

Official sources: https://www.dndbeyond.com/srd (English Creative Commons PDFs, 403 and 364 pages respectively). Page count checks verify page coverage, not semantic completeness or table correctness. Original attribution is preserved in page one and the existing index files. Text layout is modified by extraction.

Local: install poppler-utils, then run:
python3 native/tools/ingest_srd.py --lock native/tools/srd-lock.json --initialize-lock

After reviewing and committing the lock, omit --initialize-lock. The default output is the Android compendium assets directory. The workflow instead produces reviewable artifacts. Structured entry extraction and mechanical validation are separate unfinished work; existing index complete flags must remain false.
