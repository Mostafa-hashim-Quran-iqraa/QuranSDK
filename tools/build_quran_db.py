"""
Adds the Mushafs of the other riwayat to the current quran.db and writes quranDB.zip for the backend.

The Hafs tables (words, pages_v2, pages_v4) are copied as they are, so the apps that are
already published keep working with the new file.

Usage:
    python build_quran_db.py --db quran.db --json quran.json --hafs hafs.json --out ../backend \
        --riwaya warsh UthmanicWarsh_v2-1.zip warsh.json \
        --riwaya qalun UthmanicQaloun_v2-1.zip qalun.json  (and so on: shubah, duri, susi)

Each riwaya gets its own tables, named after it: words_warsh (a view of glyphs_warsh), pages_warsh, ayas_warsh, suras_warsh,
chapters_warsh and quarters_warsh.

Sources:
    Uthmanic..._v2-x.zip     King Fahd Complex: the text (csv) and the printed pages (docx)
    warsh.json, hafs.json    github.com/quran-ws/quran-text, data/mushaf (CC BY 4.0):
                             where the quarters start, and the plain spelling used by the search
"""
import unicodedata
import argparse
import bisect
import csv
import io
import json
import os
import re
import shutil
import sqlite3
import xml.etree.ElementTree as ET
import zipfile

W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
RUB = "\u06de"
ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
JUNK = " \xa0\u200f"
FIRST_AYA_MARK = 0xFC00  # the font draws aya 1's number here, aya 2's on the next one, ...


def arabic(number):
    return "".join(ARABIC_DIGITS[int(d)] for d in str(number))


def member(archive, suffix):
    return archive.read(next(n for n in archive.namelist() if n.endswith(suffix)))


def docx_pages(docx):
    """Every page of the printed Mushaf as a list of (is_centered, text) lines."""
    root = ET.fromstring(zipfile.ZipFile(io.BytesIO(docx)).read("word/document.xml"))
    pages = [[]]
    for paragraph in root.iter(W + "p"):
        jc = paragraph.find(f"{W}pPr/{W}jc")
        centered = jc is not None and jc.get(W + "val") == "center"
        text = ""

        def end_line():
            if text.strip(JUNK):
                pages[-1].append((centered, text))

        for node in paragraph.iter():
            if node.tag == W + "t":
                text += node.text or ""
            elif node.tag == W + "br":
                end_line()
                text = ""
                if node.get(W + "type") == "page":
                    pages.append([])
        end_line()
    return [page for page in pages if page]


def tokens(line):
    """The words of a line. The ۞ stays with the word after it, a number is a word of its own."""
    line = line.replace("\u200f", "").replace("\xa0", " ")
    line = re.sub(f"([{ARABIC_DIGITS}]+)", r" \1 ", line)
    line = re.sub(f"{RUB} *", RUB, line)
    return line.split()


def is_number(token):
    return all(c in ARABIC_DIGITS for c in token)


# Names a riwaya reads otherwise, for the lists. The others differ only in how they are written.
NAMES = {"warsh": {23: "المومنون"}}


def read_riwaya(args, riwaya, package, quran_text):
    """The rows of the six tables of a riwaya."""
    kfgqpc = zipfile.ZipFile(package)
    rows = list(csv.DictReader(io.StringIO(member(kfgqpc, ".csv").decode("utf-8-sig"))))
    pages = docx_pages(member(kfgqpc, ".docx"))
    mushaf, hafs = (json.load(open(p, encoding="utf-8")) for p in (quran_text, args.hafs))
    hafs_json = json.load(open(args.json, encoding="utf-8-sig"))

    keys = [(int(r["sura_no"]), int(r["aya_no"])) for r in rows]
    aya_counts = {}
    for surah, aya in keys:
        aya_counts[surah] = max(aya, aya_counts.get(surah, 0))

    # The Hafs Mushaf centres a few short lines that end a surah. They are the same in the others.
    centered_lines = set(sqlite3.connect(args.db).execute(
        "SELECT page_number, line_number FROM pages_v4 WHERE line_type = 'ayah' AND is_centered = 1"))

    # ── words and pages ───────────────────────────────────────────────────────
    words, page_rows = [], []
    text_of, place_of = {}, {}
    headings, basmalas = [], {}
    surah, aya, position = 0, 1, 0
    for page_number, lines in enumerate(pages, 1):
        for line_number, (centered, line) in enumerate(lines, 1):
            if line.startswith("سُورَةُ "):
                assert surah == 0 or aya == aya_counts[surah] + 1, f"surah {surah} is cut"
                surah, aya, position = surah + 1, 1, 0
                headings.append(drawn(" ".join(line.replace("\u200f", "").split())))
                page_rows.append((page_number, line_number, "surah_name", 1, "", "",
                                  surah, 1))
                continue
            # In Al-Fatiha some riwayat count the basmala as an aya, and it then has a number.
            if (centered and bare(line).startswith("بسم ") and aya == 1 and position == 0
                    and not any(c in ARABIC_DIGITS for c in line)):
                basmalas[surah] = drawn(" ".join(line.replace("\u200f", "").split()))
                page_rows.append((page_number, line_number, "basmallah", 1, "", "",
                                  surah, 1))
                continue
            first = len(words) + 1
            for token in tokens(line):
                position += 1
                place = place_of.setdefault((surah, aya), [page_number, line_number, 0])
                place[2] = line_number
                if is_number(token):
                    assert token == arabic(aya), f"{surah}:{aya} ends with {token}"
                    glyph, text = chr(FIRST_AYA_MARK + aya - 1), token
                else:
                    glyph, text = drawn(token), token.replace(RUB, RUB + " ")
                    text_of.setdefault((surah, aya), []).append(text)
                words.append((len(words) + 1, f"{surah}:{aya}:{position}", surah, aya, position,
                              glyph, glyph, text))
                if is_number(token):
                    aya, position = aya + 1, 0
            last_word = words[-1]
            centered = centered or (page_number, line_number) in centered_lines
            page_rows.append((page_number, line_number, "ayah", int(centered), first, len(words),
                              last_word[2], last_word[3]))
    assert (surah, aya) == (114, aya_counts[114] + 1)
    assert len(basmalas) == (112 if bare(words[0][7]) == "بسم" else 113), len(basmalas)
    fit_ayas(mushaf, text_of, aya_counts)
    quarters = quarter_rows(mushaf, words)
    juz_of = juzs(keys, quarters)
    page_rows = [(*row[:7], juz_of[row[6], row[7]]) for row in page_rows]

    # ── ayas, with the plain spelling for the search ──────────────────────────
    plain = plain_text(mushaf, hafs)
    ayas = []
    for number, (key, text) in enumerate(text_of.items(), 1):
        page, line_start, line_end = place_of[key]
        ayas.append((number, key[0], key[1], juz_of[key], page, line_start, line_end,
                     " ".join(text), plain[key]))
    id_of = {(a[1], a[2]): a[0] for a in ayas}

    # ── index ─────────────────────────────────────────────────────────────────
    # `ligature` is what the frame of a surah shows: for Hafs a word its own font turns into a
    # drawing, here the heading of the riwaya's own Mushaf, for the font of the text.
    names = NAMES.get(riwaya, {})
    surahs = [(s["id"], names.get(s["id"], s["name_ar"]), s["name_en"], aya_counts[s["id"]],
               place_of[s["id"], 1][0], headings[s["id"] - 1], basmalas.get(s["id"]))
              for s in hafs_json["suras"]]
    chapters = []
    for chapter in hafs_json["chapters"]:
        first = min((a for a in ayas if a[3] == chapter["id"]), key=lambda a: a[0])
        chapters.append((chapter["id"], chapter["name_ar"], chapter["name_en"], first[4], first[0]))
    assert len(id_of) == len(rows)
    print(f"{riwaya}: words {len(words)}, lines {len(page_rows)}, ayas {len(ayas)}, quarters {len(quarters)}")
    return {"words": words, "pages": page_rows, "ayas": ayas, "suras": surahs, "chapters": chapters,
            "quarters": [(*q[:3], page_of(page_rows, q[3])) for q in quarters]}


COLUMNS = {
    "glyphs": "id INTEGER PRIMARY KEY, surah INTEGER, ayah INTEGER, word INTEGER, glyph TEXT",
    "pages": "page_number INTEGER, line_number INTEGER, line_type TEXT, is_centered INTEGER, "
             "first_word_id INTEGER, last_word_id INTEGER, surah_number INTEGER, chapter_number INTEGER",
    "ayas": "id INTEGER PRIMARY KEY, sura INTEGER, aya INTEGER, chapter_id INTEGER, page INTEGER, "
            "line_start INTEGER, line_end INTEGER, text TEXT, aya_text TEXT",
    "suras": "id INTEGER PRIMARY KEY, name_ar TEXT, name_en TEXT, aya_numbers INTEGER, "
             "page_number INTEGER, ligature TEXT, basmala TEXT",
    "chapters": "id INTEGER PRIMARY KEY, name_ar TEXT, name_en TEXT, page_number INTEGER, "
                "first_aya_id INTEGER",
    "quarters": "id INTEGER PRIMARY KEY, sura INTEGER, aya INTEGER, page INTEGER",
}


def words_view():
    """
    The columns the table of Hafs has, from `glyphs`: written out they made the download 40% larger.
    """
    number = "ayah"
    for digit, arabic_digit in enumerate(ARABIC_DIGITS):
        number = f"replace({number}, '{digit}', '{arabic_digit}')"
    text = f"replace(replace(glyph, char({0xFE00}), ''), '{RUB}', '{RUB} ')"
    return ("CREATE VIEW words_{0} AS SELECT id, surah || ':' || ayah || ':' || word AS location, "
            "surah, ayah, word, glyph AS glyph_v4, glyph AS glyph_v2, "
            f"CASE WHEN glyph = char({FIRST_AYA_MARK - 1} + ayah) THEN {number} ELSE {text} END "
            "AS word_text FROM glyphs_{0}")


WORDS_VIEW = words_view()


def build(args):
    riwayat = [(r[0], read_riwaya(args, *r)) for r in args.riwaya]
    os.makedirs(args.out, exist_ok=True)
    path = os.path.join(args.out, "quran.db")
    shutil.copyfile(args.db, path)
    db = sqlite3.connect(path)
    with db:
        for key, tables in riwayat:
            for table, values in tables.items():
                if table == "words":
                    words, table = values, "glyphs"
                    values = [(w[0], w[2], w[3], w[4], w[5]) for w in words]
                db.execute(f"DROP TABLE IF EXISTS {table}_{key}")
                db.execute(f"CREATE TABLE {table}_{key} ({COLUMNS[table]})")
                marks = ",".join("?" * len(values[0]))
                db.executemany(f"INSERT INTO {table}_{key} VALUES ({marks})", values)
            db.execute(WORDS_VIEW.format(key))
            assert db.execute(f"SELECT * FROM words_{key} ORDER BY id").fetchall() == words
    db.execute("VACUUM")
    db.close()
    archive = os.path.join(args.out, "quranDB.zip")
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        z.write(path, "quran.db")
    print(f"{path}: {os.path.getsize(path):,} bytes; {archive}: {os.path.getsize(archive):,} bytes")


def slots(mushaf):
    """The number each word has in all the Mushafs of quran-text, so they can be matched."""
    numbering = mushaf["numbering"]
    missing = set(numbering["missing"])
    joined = {j["position"]: j["numbers"] for j in numbering["written_joined"]}
    result, following = [], 0
    for position in range(len(mushaf["words"])):
        if position in joined:
            result.append(joined[position])
            following = joined[position][-1] + 1
            continue
        while following in missing:
            following += 1
        result.append([following])
        following += 1
    assert following == numbering["total"] or set(range(following, numbering["total"])) <= missing
    return result


# The order Android's text engine puts the marks of a letter in; the ones not here come last.
MARK_ORDER = {0x651: 27, 0x64B: 28, 0x64C: 29, 0x64D: 30, 0x64E: 31, 0x64F: 32, 0x650: 33, 0x652: 34,
              0x670: 35, 0x655: 220, 0x656: 220, 0x6EA: 220}
# Marks it moves before all the others of their letter.
MOVED = "\u0654\u0655\u0658\u06dc\u06e3\u06e7\u06e8"
JOINED = {("\u0627", "\u0653"), ("\u0627", "\u0654"), ("\u0627", "\u0655"),
          ("\u0648", "\u0654"), ("\u064a", "\u0654")}


def drawn(word):
    """
    What the font is given. Before the font sees a word, Android's text engine joins some letters
    with a mark into one letter and sorts the marks, and the font then draws other than what is
    printed: شَيْـٔاً lost its yeh, the madda of لَآ stood on the wrong stroke, the dot of يُوَ۬اخِذ
    fell to the line. A variation selector before the mark, which is not seen and does not cut the
    word, keeps the marks as they are written.
    """
    result, base, last = "", "", 0
    for c in word:
        if not unicodedata.category(c) == "Mn":
            base, last = c, 0
        else:
            order = MARK_ORDER.get(ord(c), 230)
            if order < last or last and c in MOVED or (base, c) in JOINED:
                result += "\ufe00"
            last = order
        result += c
    return result


def bare(word):
    word = word.replace("\u0670", "ا").replace("ٱ", "ا")
    return re.sub("[\u0610-\u061a\u0640\u064b-\u065f\u06d6-\u06ed\u08c9-\u08ff]", "", word)


def fit_ayas(mushaf, text_of, aya_counts):
    """
    quran-text follows a newer print, which may end an aya where ours does not (Susi, 67:9). The
    ayas are those of our print: there the two of quran-text are made one.
    """
    first = 0
    for surah in mushaf["surahs"]:
        number, count = surah["number"], surah["ayah_count"]
        extra = count - aya_counts[number]
        assert extra in (0, 1), f"surah {number}: {count} ayas, {aya_counts[number]} here"
        if extra:
            ours = [len(bare("".join(text_of[number, a]))) for a in range(1, count)]
            starts = mushaf["ayah_starts"][first:first + count] + [
                (mushaf["ayah_starts"] + [len(mushaf["words"])])[first + count]]

            def distance(cut):
                kept = starts[:cut] + starts[cut + 1:]
                return sum(abs(n - len(bare("".join(mushaf["words"][a:b]))))
                           for n, a, b in zip(ours, kept, kept[1:]))

            cut = min(range(1, count), key=distance)
            print(f"  surah {number}: ayas {cut} and {cut + 1} of quran-text are one here")
            del mushaf["ayah_starts"][first + cut]
            surah["ayah_count"] = count - 1
        first += surah["ayah_count"]


def plain_text(mushaf, hafs):
    """The modern spelling of every aya, from the same words of Hafs."""
    spelling = {}
    for numbers, word, uthmani in zip(slots(hafs), hafs["rasm_imlai"], hafs["words"]):
        # 76 words have no modern spelling there: their letters are the closest to it.
        spelling[numbers[0]] = word or bare(uthmani)
    own_slots = slots(mushaf)
    starts = mushaf["ayah_starts"] + [len(mushaf["words"])]
    result, index = {}, 0
    for surah in mushaf["surahs"]:
        for aya in range(1, surah["ayah_count"] + 1):
            numbers = [n for s in own_slots[starts[index]:starts[index + 1]] for n in s]
            result[surah["number"], aya] = " ".join(spelling[n] for n in numbers if n in spelling)
            index += 1
    return result


def quarter_rows(mushaf, words):
    """The 240 quarters: every second thumn, where those are printed. The last value is the id of the first word."""
    starts = mushaf["ayah_starts"]
    key_of = [(s["number"], a) for s in mushaf["surahs"] for a in range(1, s["ayah_count"] + 1)]
    ids = {(w[2], w[3], w[4]): w[0] for w in words}
    marked = {}
    for w in words:
        if w[7].startswith(RUB):
            marked.setdefault((w[2], w[3]), w[0])
    rows = []
    starts_of_quarters = mushaf.get("rubu_al_hizb_starts") or mushaf["thumn_starts"][::2]
    for number, start in enumerate(starts_of_quarters, 1):
        key = key_of[max(0, bisect.bisect_right(starts, start) - 1)]
        rows.append((number, *key, marked.get(key, ids[(*key, 1)])))
    return rows


def juzs(keys, quarters):
    """
    The juz of every aya: a juz starts with its first quarter, where the print has its ۞. The csv
    has some start a few ayas earlier, at the top of the page.
    """
    starts = {(q[1], q[2]) for q in quarters[::8]}
    result, juz = {}, 0
    for key in keys:
        juz += key in starts
        result[key] = juz
    assert juz == 30
    return result


def page_of(page_rows, word_id):
    return next(r[0] for r in page_rows if r[2] == "ayah" and r[4] <= word_id <= r[5])


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", required=True)
    parser.add_argument("--json", required=True)
    parser.add_argument("--hafs", required=True)
    parser.add_argument("--riwaya", nargs=3, action="append", required=True,
                        metavar=("NAME", "PACKAGE", "QURAN_TEXT"))
    parser.add_argument("--out", required=True)
    build(parser.parse_args())
