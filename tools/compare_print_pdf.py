"""
Compares the pages of a riwaya in quran.db with its PDF from the King Fahd Complex, as pictures.

    python compare_print_pdf.py warsh quran.db kfgqpc_warsh.ttf warsh.pdf [folder for pictures [last page]]

Each word is drawn where the PDF has it, from its largest letters outwards. Then no ink of ours may
be missing from the PDF, and none of the PDF's from ours, beyond SHIFT: a mark that is lost, added
or on another letter is far larger. Needs pymupdf, uharfbuzz, freetype-py, fonttools and pillow.
"""
import collections
import concurrent.futures
import pathlib
import sqlite3
import sys

import freetype
import numpy as np
import pymupdf
import uharfbuzz as hb
from PIL import Image

PX = 64          # pixels per em
SHIFT = 4        # pixels two drawings of a mark may be apart: 0.06 of the font size
MIN_INK = 12     # pixels beyond it that count as a difference


def read(db_path, riwaya):
    db = sqlite3.connect(db_path)
    words = {i: (loc, g) for i, loc, g in db.execute(f"SELECT id, location, glyph_v4 FROM words_{riwaya}")}
    pages = collections.defaultdict(list)
    headings = dict(db.execute(f"SELECT id, ligature FROM suras_{riwaya}"))
    basmalas = dict(db.execute(f"SELECT id, basmala FROM suras_{riwaya}"))
    for row in db.execute(f"SELECT * FROM pages_{riwaya} ORDER BY page_number, line_number"):
        line = []
        if row[2] == "surah_name":
            line = [(f"heading {row[6]}", w) for w in headings[row[6]].split()]
        if row[2] == "ayah":
            for i in range(row[4], row[5] + 1):
                loc, text = words[i]
                # The rub sign is drawn apart from its word.
                line += [(loc, p) for p in (["۞", text[1:]] if text.startswith("۞") else [text])]
        elif row[2] == "basmallah":
            line = [(f"basmala {row[6]}", w) for w in basmalas[row[6]].split()]
        if line:
            pages[row[0]].append((row[1], line))
    return pages


class Drawer:
    def __init__(self, font_path):
        self.font = hb.Font(hb.Face(hb.Blob.from_file_path(font_path)))
        self.face = freetype.Face(font_path)
        self.face.set_pixel_sizes(PX, PX)
        self.shapes, self.bitmaps, self.boxes = {}, {}, {}

    def shape(self, text):
        """The glyphs of a word: number, x and y in pixels from its left end, advance."""
        if text not in self.shapes:
            buffer = hb.Buffer()
            buffer.add_str(text)
            buffer.guess_segment_properties()
            hb.shape(self.font, buffer)
            x, result = 0, []
            for info, at in zip(buffer.glyph_infos, buffer.glyph_positions):
                result.append((info.codepoint, (x + at.x_offset) * PX / 2048, at.y_offset * PX / 2048,
                               at.x_advance))
                x += at.x_advance
            self.shapes[text] = result
        return self.shapes[text]

    def bitmap(self, glyph):
        if glyph not in self.bitmaps:
            self.face.load_glyph(glyph, freetype.FT_LOAD_RENDER | freetype.FT_LOAD_NO_HINTING)
            slot = self.face.glyph
            b = slot.bitmap
            ink = np.array(b.buffer, np.uint8).reshape(b.rows, b.pitch)[:, :b.width] if b.rows else None
            self.bitmaps[glyph] = (ink, slot.bitmap_left, slot.bitmap_top)
        return self.bitmaps[glyph]

    def advance(self, glyph):
        return self.font.get_glyph_h_advance(glyph)

    def draw(self, target, glyph, x, y):
        ink, left, top = self.bitmap(glyph)
        if ink is None:
            return
        x, y = round(x) + left, round(y) - top
        area = target[max(y, 0):y + ink.shape[0], max(x, 0):x + ink.shape[1]]
        np.maximum(area, ink[max(-y, 0):, max(-x, 0):][:area.shape[0], :area.shape[1]], out=area)


def grown(picture):
    """Every pixel takes the darkest ink within SHIFT of it."""
    for _ in range(2):   # rows, then columns
        result = picture.copy()
        for d in range(1, SHIFT + 1):
            np.maximum(result[d:], picture[:-d], out=result[d:])
            np.maximum(result[:-d], picture[d:], out=result[:-d])
        picture = result.T
    return picture


def compare(job):
    riwaya, db_path, font_path, pdf_path, numbers, out = job
    pages, drawer = read(db_path, riwaya), Drawer(font_path)
    pdf = pymupdf.open(pdf_path)
    results, total = [], 0
    for number in numbers:
        page = pdf[number - 1]
        glyphs, sizes = [], collections.Counter()
        for span in page.get_texttrace():
            if "uthmanic" in span["font"].lower() or "kfgqpc" in span["font"].lower():
                sizes[span["size"]] += len(span["chars"])
                glyphs += [(c[1], c[2][0], c[2][1], span["size"]) for c in span["chars"] if c[1] != -1]
        zoom = PX / sizes.most_common(1)[0][0]
        height, width = int(page.rect.height * zoom) + 2, int(page.rect.width * zoom) + 2
        printed, ours = np.zeros((height, width), np.uint8), np.zeros((height, width), np.uint8)
        by_id = collections.defaultdict(list)
        blank = {g for g in {g[0] for g in glyphs} if drawer.bitmap(g)[0] is None}
        for g, x, y, size in glyphs:
            if g not in blank and abs(size * zoom - PX) < 0.05 * PX:
                by_id[g].append((x * zoom, y * zoom))
                drawer.draw(printed, g, x * zoom, y * zoom)

        # The lines of the page: the heights at which most letters stand.
        heights = collections.Counter(round(y) for g, ats in by_id.items() if drawer.advance(g) for _, y in ats)
        rows = []
        for y, _ in heights.most_common():
            if len(rows) < len(pages[number]) and all(abs(y - row) > 0.9 * PX for row in rows):
                rows.append(y)
        rows.sort()
        if len(rows) != len(pages[number]):
            results.append((number, "lines", len(pages[number]), "in the PDF", len(rows)))
            continue

        placed = []
        for (line_number, line), line_y in zip(pages[number], rows):
            # The end of the line's first letter.
            right = max(x + drawer.advance(g) * PX / 2048 for g, ats in by_id.items() for x, y in ats
                        if abs(y - line_y) <= 4)
            gap = 7
            row_starts = [x for g, ats in by_id.items() if drawer.advance(g) for x, y in ats if abs(y - line_y) <= 4]
            for loc, text in line:
                shaped = [g for g in drawer.shape(text) if drawer.bitmap(g[0])[0] is not None]
                # The PDF draws some words, and the numbers, as one glyph of its own.
                candidates = [(x - g[1], y + g[2]) for g in shaped if g[3] for x, y in by_id[g[0]]]
                word_width = sum(g[3] for g in shaped) * PX / 2048
                best = None
                for left, y in candidates:
                    if abs(y - line_y) > 4 or not -gap * PX < left + word_width - right < 0.15 * PX:
                        continue
                    hits = sum(any(abs(px - left - g[1]) <= SHIFT and abs(py - y + g[2]) <= SHIFT
                                   for px, py in by_id[g[0]]) for g in shaped)
                    rank = (min(hits, 0.8 * len(shaped)), left, hits)
                    if best is None or rank > best[0]:
                        best = (rank, left, y)
                if best is None or best[0][0] < 0.6 * len(shaped):
                    # By picture: the place where most of its ink is in the PDF.
                    word_box = np.zeros((4 * PX, int(word_width) + 2 * PX), np.uint8)
                    for g, dx, dy, _ in shaped:
                        drawer.draw(word_box, g, PX + dx, 2 * PX - dy)
                    ink = (word_box > 128).nonzero()
                    score = -1
                    starts = {round(x) + d for x in row_starts for d in range(-2, 3)}
                    if best is not None:
                        starts.add(round(best[1]))
                    for left in starts:
                        if not -gap * PX < left + word_width - right < 0.3 * PX:
                            continue
                        xs, ys = ink[1] + left - PX, ink[0] + line_y - 2 * PX
                        inside = (xs >= 0) & (xs < width) & (ys >= 0) & (ys < height)
                        found = int((printed[ys[inside], xs[inside]] > 128).sum())
                        found *= 1 - 0.12 * max(right - left - word_width, 0) / PX   # the nearer, the likelier
                        if found > score * 1.02 or found > score * 0.98 and left > best[1]:
                            score, best = found, ((0, left, 0), left, line_y)
                if best is None:
                    results.append((number, line_number, loc, text, "no place found"))
                    continue
                left, y = best[1:]
                placed.append([line_number, loc, text, shaped, (left, y)])
                right = left

        for word in placed:
            for g, dx, dy, _ in word[3]:
                drawer.draw(ours, g, word[4][0] + dx, word[4][1] - dy)
        wide_printed, wide_ours = grown(printed), grown(ours)
        missing = (ours > 160) & (wide_printed < 80)
        extra = (printed > 160) & (wide_ours < 80)
        page_bad = False
        for line_number, loc, text, shaped, at, *_ in placed:
            total += 1
            # The area around the word; its own ink is drawn only there.
            y0, x0 = max(int(at[1]) - 2 * PX, 0), max(int(at[0]) - PX, 0)
            end = int(at[0] + sum(g[3] for g in shaped) * PX / 2048) + PX
            own = np.zeros((min(4 * PX, height - y0), min(end, width) - x0), np.uint8)
            for g, dx, dy, _ in shaped:
                drawer.draw(own, g, at[0] + dx - x0, at[1] - dy - y0)
            ys, xs = np.nonzero(own)
            box = (slice(max(y0 + ys.min() - 8, 0), y0 + ys.max() + 9),
                   slice(max(x0 + xs.min() - 4, 0), x0 + xs.max() + 5))
            area = missing[y0:y0 + own.shape[0], x0:x0 + own.shape[1]]
            lost, added = int((area & (own > 160)).sum()), int(extra[box].sum())
            if lost > MIN_INK or added > MIN_INK:
                page_bad = True
                results.append((number, line_number, loc, text, f"ours only {lost}, PDF only {added}"))
                if out:
                    a, b = printed[box], ours[box]
                    pair = 255 - np.hstack([a, np.zeros((a.shape[0], 20), np.uint8), b])
                    Image.fromarray(pair).save(pathlib.Path(out) / f"{loc.replace(':', '_')}.png")
        outside = int(extra.sum())
        if outside > MIN_INK and not page_bad:
            results.append((number, "ink of the PDF outside our words", outside))
    return total, results


def main():
    riwaya, db_path, font_path, pdf_path, *rest = sys.argv[1:]
    out = rest[0] if rest else None
    last = int(rest[1]) if len(rest) > 1 else 604
    if out:
        pathlib.Path(out).mkdir(parents=True, exist_ok=True)
    workers = 6
    jobs = [(riwaya, db_path, font_path, pdf_path, list(range(1 + i, last + 1, workers * 4)), out)
            for i in range(workers * 4)]
    total, results = 0, []
    with concurrent.futures.ProcessPoolExecutor(workers) as pool:
        for count, found in pool.map(compare, jobs):
            total += count
            results += found
    print(f"{total} words compared, {len(results)} differ on {len({r[0] for r in results})} pages")
    for result in sorted(results, key=lambda r: r[0]):
        print(result)
    return 1 if results else 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main())
