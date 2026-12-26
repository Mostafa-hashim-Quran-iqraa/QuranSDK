"""
Writes what RiwayaMushafTest reads: python export_riwaya_test_data.py warsh quran.db font.ttf folder
Needs uharfbuzz.
"""
import json
import pathlib
import sqlite3
import sys

import uharfbuzz as hb

riwaya, db_path, font_path, out = sys.argv[1:]
out = pathlib.Path(out)
out.mkdir(parents=True, exist_ok=True)
db = sqlite3.connect(db_path)
face = hb.Face(hb.Blob.from_file_path(font_path))
font = hb.Font(face)


def dicts(query):
    cursor = db.execute(query)
    names = [column[0] for column in cursor.description]
    return [dict(zip(names, row)) for row in cursor]


def tsv(name, rows):
    text = "\n".join("\t".join(str(value) for value in row) for row in rows)
    (out / name).write_text(text, encoding="utf-8", newline="\n")


def advance(text):
    buffer = hb.Buffer()
    buffer.add_str(text)
    buffer.guess_segment_properties()
    hb.shape(font, buffer)
    return sum(p.x_advance for p in buffer.glyph_positions) / face.upem


ayas = dicts(f"SELECT * FROM ayas_{riwaya} ORDER BY id")
chapters = dicts(f"SELECT * FROM chapters_{riwaya} ORDER BY id")
suras = dicts(f"SELECT * FROM suras_{riwaya} ORDER BY id")
for sura in suras:
    sura["ayas"] = [
        {k: str(v) if k in ("id", "sura", "aya", "line_start", "line_end") else v for k, v in a.items()}
        for a in ayas if a["sura"] == sura["id"]
    ]
    sura["chapters"] = []
for row in suras + chapters:
    row["id"] = str(row["id"])
(out / "quran.json").write_text(
    json.dumps({"suras": suras, "chapters": chapters}, ensure_ascii=False), encoding="utf-8")
words = db.execute(
    f"SELECT id, location, surah, ayah, word, glyph_v4, word_text FROM words_{riwaya} ORDER BY id").fetchall()
tsv("words.tsv", words)
tsv("pages.tsv", db.execute(f"SELECT * FROM pages_{riwaya} ORDER BY page_number, line_number"))
tsv("quarters.tsv", db.execute(f"SELECT sura, aya, page FROM quarters_{riwaya} ORDER BY id"))
parts = {"۞"} | {w[5].removeprefix("۞") for w in words}
tsv("widths.tsv", [(part, advance(part)) for part in sorted(parts)])
