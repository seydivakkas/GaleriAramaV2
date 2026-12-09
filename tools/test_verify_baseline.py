import csv
import hashlib
import json
import tempfile
import unittest
from pathlib import Path
from verify_baseline import validate, MODES

class BaselineTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        def artifact(name, content):
            path = self.root / name
            path.write_text(content, encoding="utf-8")
            return {"path": name, "sha256": hashlib.sha256(path.read_bytes()).hexdigest()}
        ids = ["Q%03d" % i for i in range(100)]
        rows = "method,query_id,ndcg_at_10,recall_at_10,mrr,latency_ms\n"
        rows += "".join(f"{m},{q},0.5,0.5,0.5,10\n" for m in sorted(MODES) for q in ids)
        self.data = {"v1_commit":"a"*40, "device":"TEST FIXTURE", "android_version":"test",
                     "run_date_utc":"test", "protocol":"test",
                     "artifacts":{"corpus_manifest":artifact("corpus.csv","fixture"),
                                  "qrels":artifact("qrels.csv","fixture"),
                                  "queries":artifact("queries.csv","query_id\n"+"\n".join(ids)+"\n"),
                                  "results":artifact("results.csv",rows)},
                     "models":[artifact("model.bin","fixture")]}
        self.manifest = self.root / "manifest.json"
    def run_validation(self):
        self.manifest.write_text(json.dumps(self.data), encoding="utf-8")
        return validate(self.manifest)
    def test_valid_fixture(self):
        self.assertEqual(500, self.run_validation())
    def test_missing_commit(self):
        self.data["v1_commit"] = None
        with self.assertRaises(ValueError): self.run_validation()
    def test_tampering(self):
        (self.root / "model.bin").write_text("changed")
        with self.assertRaises(ValueError): self.run_validation()
    def test_incomplete_results(self):
        path = self.root / "results.csv"
        path.write_text("\n".join(path.read_text().splitlines()[:-1])+"\n")
        self.data["artifacts"]["results"]["sha256"] = hashlib.sha256(path.read_bytes()).hexdigest()
        with self.assertRaises(ValueError): self.run_validation()
    def test_traversal(self):
        self.data["models"][0]["path"] = "../outside.bin"
        with self.assertRaises(ValueError): self.run_validation()
    def test_invalid_metric(self):
        path = self.root / "results.csv"
        path.write_text(path.read_text().replace("0.5,0.5,0.5,10", "NaN,0.5,0.5,10", 1))
        self.data["artifacts"]["results"]["sha256"] = hashlib.sha256(path.read_bytes()).hexdigest()
        with self.assertRaises(ValueError): self.run_validation()

if __name__ == "__main__":
    unittest.main()
