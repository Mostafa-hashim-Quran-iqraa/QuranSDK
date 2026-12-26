"""
Checks the tables of a riwaya in quran.db against sources the builder did not take them from.

    python verify_quran_db.py --riwaya warsh --db quran.db --old-db old/quran.db \
        --kfgqpc UthmanicWarsh_v2-1.zip --quran-text warsh.json

- The words, lines and pages are read from the printed pages (docx) of the King Fahd Complex.
  Here they are compared with its data file (csv), and with the newer release (v3) that
  quran-text publishes, which is written with other codepoints.
- The Hafs tables must be the ones of the old database, row by row.
"""
import argparse
import collections
import csv
import io
import re
import json
import sqlite3
import sys
import zipfile

sys.stdout.reconfigure(encoding="utf-8")
MARKS = re.compile("[\u0610-\u061a\u0640\u064b-\u065f\u0670\u06d6-\u06ed\u0888\u08c9-\u08ff]")
# How v3 writes what v2.1 writes: an alef with its wasl vowel is one letter, and so on.
V3 = {"\u0870": "اَ", "\u0871": "اَ", "\u0872": "اُ", "\u0873": "اُ", "\u0874": "اِ", "\u0875": "اِ", "\u0877": "اِ", "\u0876": "اِ",
      "\u0878": "ا", "\u0879": "ا"}
# Letters that one release writes as a letter and the other as a mark: the seat of a hamza, a
# madda over an alef, the small yeh of النبيين, the small noon of ننجي and the dot of a softened
# hamza.
SAME = {"ئ": "ي", "ى": "ي", "آ": "ا", "ء": "", "\u06d1": "", "\u06e8": "ن", "\u0887": "", "ۓ": "ے"}
# Words the newer print spells otherwise, by their place in quran-text. Ours are as in our PDF.
CHANGED = {"qalun": {22424: "ولي", 58744: "الأبواب", 75186: "أبوابا"}}
failures = []


def check(name, ok, detail=""):
    print(("ok    " if ok else "FAIL  ") + name + (f"  {detail}" if detail else ""))
    if not ok:
        failures.append(name)


def skeleton(word):
    for new, old in (V3 | SAME).items():
        word = word.replace(new, old)
    return MARKS.sub("", word).replace("\u200f", "")


def main(args):
    db, old = sqlite3.connect(args.db), sqlite3.connect(args.old_db)
    for table in ("words", "pages_v4", "pages_v2"):
        query = f"SELECT * FROM {table}"
        check(f"{table} is unchanged", db.execute(query).fetchall() == old.execute(query).fetchall())

    key = args.riwaya
    v3 = json.load(open(args.quran_text, encoding="utf-8"))
    words = db.execute("SELECT id, location, surah, ayah, word, glyph_v4, glyph_v2, word_text "
                       f"FROM words_{key} ORDER BY id").fetchall()
    pages = db.execute(f"SELECT * FROM pages_{key} ORDER BY page_number, line_number").fetchall()
    ayas = db.execute(f"SELECT * FROM ayas_{key} ORDER BY id").fetchall()
    number = lambda w: w[7].isdigit()

    # ── the shape of the tables ───────────────────────────────────────────────
    check("ids count from 1", [w[0] for w in words] == list(range(1, len(words) + 1)))
    check("locations are unique", len({w[1] for w in words}) == len(words))
    by_page = collections.Counter(p[0] for p in pages)
    check("604 pages of 15 lines, 8 on the first two",
          [by_page[n] for n in range(1, 605)] == [8, 8] + [15] * 602 and len(by_page) == 604)
    ranges = [(p[4], p[5]) for p in pages if p[2] == "ayah"]
    check("the lines hold every word once, in order",
          [i for a, b in ranges for i in range(a, b + 1)] == [w[0] for w in words])
    kinds = collections.Counter(p[2] for p in pages)
    # Where the basmala of Al-Fatiha is an aya, it is a line of words.
    basmalas = 112 if key in ("hafs", "shubah") else 113
    check(f"114 headings, {basmalas} basmalas",
          kinds["surah_name"] == 114 and kinds["basmallah"] == basmalas, str(dict(kinds)))
    suras = db.execute(f"SELECT id, ligature, basmala FROM suras_{key} ORDER BY id").fetchall()
    check("the surahs with a line for the basmala have its text",
          {p[6] for p in pages if p[2] == "basmallah"} == {s[0] for s in suras if s[2]})
    check("every basmala has the same letters",
          {MARKS.sub("", s[2]).replace("\ufe00", "").replace("ٱ", "ا") for s in suras if s[2]} == {"بسم الله الرحمن الرحيم"})
    headings = [s[1] for s in suras]
    check("114 surahs have the heading of their Mushaf",
          len(set(headings)) == 114 and all(h.startswith("سُورَةُ ") for h in headings))
    check("no yeh that Android would join with its hamza",
          not any(re.search("\u064a[\u064b-\u0653]*\u0654", w[5]) for w in words))
    check("no alef that Android would join with its madda", not any("\u0627\u0653" in w[5] for w in words))

    # ── the Complex's own data file ───────────────────────────────────────────
    archive = zipfile.ZipFile(args.kfgqpc)
    data = archive.read(next(n for n in archive.namelist() if n.endswith(".csv")))
    rows = list(csv.DictReader(io.StringIO(data.decode("utf-8-sig"))))
    clean = lambda t: re.sub("[ \xa0\u200c\ufe00\u200f]", "", t)
    joined = collections.defaultdict(str)
    line_of = {}
    for p in pages:
        if p[2] == "ayah":
            for i in range(p[4], p[5] + 1):
                line_of[i] = (p[0], p[1])
    places = collections.defaultdict(list)
    for w in words:
        joined[w[2], w[3]] += w[5]
        places[w[2], w[3]].append(line_of[w[0]])
    text_diff, place_diff, juz_diff = [], [], []
    for row, aya in zip(rows, ayas):
        aya_key = (int(row["sura_no"]), int(row["aya_no"]))
        # The csv of Shubah writes the number of 2:286 in digits, the others as the sign of the font.
        printed = re.sub("[٠-٩]+", chr(0xFBFF + aya_key[1]), clean(row["aya_text"]))
        if printed != clean(joined[aya_key]):
            text_diff.append(aya_key)
        at = places[aya_key]
        page = "-".join(str(n) for n in sorted({p for p, _ in at}))
        if (page, int(row["line_start"]), int(row["line_end"])) != (row["page"], at[0][1], at[-1][1]):
            place_diff.append((aya_key, page, at[0][1], at[-1][1], row["page"], row["line_start"], row["line_end"]))
        if (aya[1], aya[2]) != aya_key:
            place_diff.append((aya_key, "number"))
        if aya[3] != int(row["jozz"]):
            juz_diff.append(aya_key)
    check(f"{len(rows)} ayas", len(ayas) == len(rows))
    check("csv: every aya has the same text and number", not text_diff, str(text_diff[:20]))
    check("csv: every aya has the same page and lines", not place_diff, str(place_diff[:12]))

    # Ours follows the ۞ of the print, the csv the top of the page: at most the ayas between them.
    check("csv: every aya has the same juz, but for a few before a ۞", len(juz_diff) <= 10, str(juz_diff))

    # ── the newer release ─────────────────────────────────────────────────────
    changed = CHANGED.get(key, {})
    new_words = [changed.get(i, w) for i, w in enumerate(v3["words"])]
    starts = v3["ayah_starts"]
    mine = [w for w in words if not number(w)]
    a = "".join(skeleton(w[7].replace("۞ ", "")) for w in mine).replace("۩", "")
    b = "".join(skeleton(w) for w in new_words[starts[0]:])
    check("v3: the same letters from the first word to the last", a == b,
          "" if a == b else str(next((a[max(0, i-20):i+20], b[max(0, i-20):i+20])
                                     for i, (x, y) in enumerate(zip(a, b)) if x != y)))

    def letters_before(tokens):
        total, result = 0, []
        for token in tokens:
            result.append(total)
            total += len(token)
        return result

    offsets = letters_before(skeleton(w[7].replace("۞ ", "")).replace("۩", "") for w in mine)
    at = {w[0]: o for w, o in zip(mine, offsets)}
    new_at = letters_before(skeleton(w) for w in new_words[starts[0]:])
    line_starts = []
    for first, last in ranges:
        # A line may start with the number of an aya: v3 has none.
        line_starts.append(next((at[i] for i in range(first, last + 1) if i in at), None))
    theirs = sorted({new_at[x - starts[0]] for x in v3["line_starts"] if x >= starts[0]})
    ours = sorted({x for x in line_starts if x is not None})
    diff = sorted(set(ours) ^ set(theirs))
    # The csv, checked above, and the PDF of our release have the lines as we do.
    check("v3: every line starts with the same word, but for up to 3", len(diff) <= 6, f"{len(diff)} differ {diff[:10]}")
    page_first = {}
    for p in pages:
        if p[2] == "ayah" and p[0] not in page_first:
            page_first[p[0]] = next(at[i] for i in range(p[4], p[5] + 1) if i in at)
    v3_pages = [new_at[max(0, x - starts[0])] for x in v3["page_starts"]]
    check("v3: every page starts with the same word", [page_first[n] for n in range(1, 605)] == v3_pages)
    first_ids = {}
    for w in mine:
        first_ids.setdefault((w[2], w[3]), w[0])
    ours, theirs = [at[i] for i in first_ids.values()], [new_at[x - starts[0]] for x in starts]
    # The newer print of Susi ends an aya inside our 67:9.
    more = 1 if key == "susi" else 0
    check("v3: every aya starts with the same word",
          set(ours) <= set(theirs) and len(theirs) == len(ours) + more, str(
        [k for k, i in first_ids.items() if at[i] not in set(theirs)] +
        [f"{len(set(theirs) - set(ours))} more in v3"]))

    # ── the index ─────────────────────────────────────────────────────────────
    quarters = db.execute(f"SELECT * FROM quarters_{key} ORDER BY id").fetchall()
    order = {(x[1], x[2]): x[0] for x in ayas}
    ids = [order[q[1], q[2]] for q in quarters]
    check("240 quarters in order", len(ids) == 240 and ids == sorted(set(ids)))
    chapters = db.execute(f"SELECT * FROM chapters_{key} ORDER BY id").fetchall()
    check("every juz starts with a quarter", [ids[i * 8] for i in range(30)] == [c[4] for c in chapters])
    marked = {(w[2], w[3]) for w in words if w[7].startswith("۞")}
    unmarked = [q for q in quarters if (q[1], q[2]) not in marked]
    print("      quarters without a ۞ in the text (printed in the margin or a surah starts):", len(unmarked))
    check("no aya without its plain text", all(x[8].strip() for x in ayas))
    print("\n" + (f"{len(failures)} checks failed" if failures else "all checks passed"))
    return 1 if failures else 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    for option in ("--riwaya", "--db", "--old-db", "--kfgqpc", "--quran-text"):
        parser.add_argument(option, required=True)
    sys.exit(main(parser.parse_args()))
