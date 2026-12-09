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
        ids = ["Q%03d" % i for i in range(100)]
        results = "method,query_id,ndcg_at_10,recall_at_10,mrr,latency_ms\n"
        results += "".join(f"{m},{q},0.5,0.5,0.5,10\n" for m in sorted(MODES) for q in ids)
        self.data = {
            "schema_version":2, "v1_commit":"a"*40, "device":"TEST FIXTURE",
            "android_version":"test", "run_date_utc":"2026-01-01T00:00:00Z",
            "protocol":"test only", "index_settings":"fixture",
            "artifacts":{
                "corpus_manifest":self.artifact("corpus.csv","media_id\nM1\n"),
                "qrels":self.artifact("qrels.csv","query_id,media_id,relevance\n"+"".join(f"{q},M1,1\n" for q in ids)),
                "queries":self.artifact("queries.csv","query_id,query_text\n"+"".join(f"{q},fixture\n" for q in ids)),
                "results":self.artifact("results.csv",results),
                "raw_results":self.artifact("raw.csv","test only")},
            "models":[dict(self.artifact("vision.bin","fixture"),role="vision"),
                      dict(self.artifact("text.bin","fixture"),role="text")]}
        self.manifest = self.root / "manifest.json"
    def artifact(self,name,content):
        path = self.root / name
        path.write_text(content, encoding="utf-8")
        return {"path":name,"sha256":hashlib.sha256(path.read_bytes()).hexdigest()}
    def replace(self,key,content):
        self.data["artifacts"][key] = self.artifact(self.data["artifacts"][key]["path"],content)
    def contents(self,key):
        return (self.root / self.data["artifacts"][key]["path"]).read_text()
    def run_validation(self):
        self.manifest.write_text(json.dumps(self.data),encoding="utf-8")
        return validate(self.manifest)
    def reject(self):
        with self.assertRaises(ValueError): self.run_validation()
    def test_valid_fixture(self):
        self.assertEqual(500,self.run_validation())
    def test_missing_commit(self):
        self.data["v1_commit"]=None
        self.reject()
    def test_tampering(self):
        (self.root/"vision.bin").write_text("changed")
        self.reject()
    def test_incomplete_results(self):
        self.replace("results","\n".join(self.contents("results").splitlines()[:-1])+"\n")
        self.reject()
    def test_traversal(self):
        self.data["models"][0]["path"]="../outside.bin"
        self.reject()
    def test_invalid_metric(self):
        self.replace("results",self.contents("results").replace("0.5,0.5,0.5,10","NaN,0.5,0.5,10",1))
        self.reject()
    def test_invalid_corpus_header(self):
        self.replace("corpus_manifest","fixture")
        self.reject()
    def test_unknown_qrels_media(self):
        self.replace("qrels",self.contents("qrels").replace(",M1,",",M2,",1))
        self.reject()
    def test_missing_qrels_query(self):
        self.replace("qrels","\n".join(self.contents("qrels").splitlines()[:-1])+"\n")
        self.reject()
    def test_duplicate_qrels(self):
        self.replace("qrels",self.contents("qrels")+"Q000,M1,1\n")
        self.reject()
    def test_bad_timestamp(self):
        self.data["run_date_utc"]="not a timestamp"
        self.reject()
    def test_missing_text_model(self):
        self.data["models"].pop()
        self.reject()
    def test_duplicate_file(self):
        self.data["artifacts"]["raw_results"]=dict(self.data["artifacts"]["results"])
        self.reject()
    def test_blank_query(self):
        self.replace("queries",self.contents("queries").replace("Q000,fixture","Q000,",1))
        self.reject()
    def test_missing_raw_export(self):
        del self.data["artifacts"]["raw_results"]
        self.reject()

if __name__ == "__main__":
    unittest.main()
