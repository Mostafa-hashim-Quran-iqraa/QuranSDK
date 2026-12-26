"""
Holds what an Android device draws for every word of a riwaya against the drawing that
compare_print_pdf.py found equal to the printed mushaf.

    python compare_android_drawing.py words warsh quran.db words.txt
        writes the words; then: adb push words.txt /data/local/tmp/<riwaya>_words.txt,
        run RiwayaDrawingTest, and take <riwaya>_drawn.bin.gz from the files of com.blacksmith.quranlib.test
    python compare_android_drawing.py check words.txt kfgqpc_warsh.ttf warsh_drawn.bin.gz [picture.png]
"""
import gzip
import sqlite3
import struct
import sys

import numpy as np
from PIL import Image

import compare_print_pdf as pdf


def words(riwaya, db_path, out):
    db = sqlite3.connect(db_path)
    found = [w for w, in db.execute(f"SELECT glyph_v4 FROM words_{riwaya} GROUP BY glyph_v4 ORDER BY MIN(id)")]
    found += [h for h, in db.execute(f"SELECT ligature FROM suras_{riwaya} ORDER BY id")]
    basmalas = [b for b, in db.execute(f"SELECT DISTINCT basmala FROM suras_{riwaya} WHERE basmala NOT NULL")]
    found += sorted({w for b in basmalas for w in b.split()})
    open(out, "w", encoding="utf-8", newline="\n").write("\n".join(found))
    print(len(found), "words")


def check(words_path, font_path, drawn_path, picture=None):
    drawer = pdf.Drawer(font_path)
    data = gzip.open(drawn_path).read()
    at, bad = 0, []
    texts = open(words_path, encoding="utf-8").read().split("\n")
    for text in texts:
        advance, width = struct.unpack_from(">fH", data, at)
        row = (width + 7) // 8
        bits = np.frombuffer(data, np.uint8, row * 4 * pdf.PX, at + 6).reshape(-1, row)
        at += 6 + row * 4 * pdf.PX
        android = np.unpackbits(bits, axis=1)[:, :width] * np.uint8(255)
        shaped = drawer.shape(text)
        ours = np.zeros_like(android)
        for g, x, y, _ in shaped:
            drawer.draw(ours, g, pdf.PX + x, 2 * pdf.PX - y)
        # Closer than for the PDF: the same font at the same size.
        lost = int(((ours > 160) & (pdf.grown(android) == 0)).sum())
        added = int(((android > 0) & (pdf.grown(ours) < 80)).sum())
        expected = sum(g[3] for g in shaped) * pdf.PX / 2048
        if lost > pdf.MIN_INK or added > pdf.MIN_INK or abs(advance - expected) > max(3, 0.03 * expected):
            bad.append((text, lost, added, round(advance - expected, 1), ours, android))
    assert at == len(data), "the drawings are not of these words"
    print(f"{len(texts)} words drawn, {len(bad)} differ")
    for text, lost, added, wider, *_ in bad[:60]:
        print(text, ascii(text), "missing", lost, "added", added, "wider", wider)
    if picture and bad:
        sheet = Image.new("L", (1800, 1300), 200)
        x = y = 5
        for *_, ours, android in bad:
            pair = Image.fromarray(255 - np.hstack([ours, android])[pdf.PX // 2:])
            if x + pair.width > 1795:
                x, y = 5, y + 230
            if y > 1080:
                break
            sheet.paste(pair, (x, y))
            x += pair.width + 10
        sheet.save(picture)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit({"words": words, "check": check}[sys.argv[1]](*sys.argv[2:]))
