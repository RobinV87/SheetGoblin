import unittest
from unittest.mock import patch
import ingest_srd as s

class IngestionTest(unittest.TestCase):
    def test_bad_pdf(self):
        with self.assertRaises(ValueError):
            s.extract(b"html", 1)
    def test_checksum(self):
        with self.assertRaises(ValueError):
            s.build("5.1", b"pdf", "wrong")
    @patch("ingest_srd.subprocess.check_output")
    def test_page_coverage(self, run):
        run.return_value = b"Creative Commons\fSecond page\f"
        self.assertEqual(len(s.extract(b"%PDF-1.7", 2)), 2)
        with self.assertRaises(ValueError):
            s.extract(b"%PDF-1.7", 3)
    @patch("ingest_srd.extract")
    def test_manifest(self, extract):
        extract.return_value = ["Creative Commons"] * 403
        p = s.build("5.1", b"%PDF-1.7")
        self.assertEqual(p["pages"][-1]["page"], 403)
        self.assertFalse(p["mechanicsComplete"])
        self.assertEqual(p["pages"][0]["sha256"], s.digest(b"Creative Commons"))
