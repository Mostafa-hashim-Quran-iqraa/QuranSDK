"""Makes the images of the surah frames and the page borders of the SDK.

    python build_frames.py <folder with quran-assets> <quran_android's chapter_hdr.png> <res folder> [name ...]

The drawings are those of https://github.com/quran-ws/quran-assets (assets/surah-headers and
assets/page-frames), which quran-engine draws its pages with. A page border is cut into the two
pieces that make it at any size: its top left corner, and one repeat of its left side.
"""
import concurrent.futures
import json
import pathlib
import sys

import pymupdf
from PIL import Image

NAMES = {
    "mushaf-warsh": "warsh", "mushaf-qalon": "qalun", "mushaf-douri": "duri",
    "mushaf-sousi": "susi", "mushaf-shubah": "shubah", "mushaf-hafs-adi": "hafs",
    "mushaf-hafs-madinah-kabir": "madinah_large", "mushaf-hafs-madinah-mumtaza": "madinah_fine",
    "mushaf-hafs-madinah-mumtaza-1414": "madinah_1414",
}
HEADER_WIDTH = 1200
BORDER_DEPTH = 110


def draw(svg, scale, clip=None):
    page = pymupdf.open(svg)[0]
    pixels = page.get_pixmap(matrix=pymupdf.Matrix(scale, scale), clip=clip, alpha=True)
    # The pixels are multiplied by their alpha.
    return Image.frombytes(
        "RGBa", (pixels.width, pixels.height), bytes(pixels.samples)).convert("RGBA")


def save(image, folder, name):
    image.save(folder / f"{name}.webp", quality=92, method=6, exact=False)


def build(source, name, root, out):
    svg = root / "surah-headers" / source / "color.svg"
    save(draw(svg, HEADER_WIDTH / pymupdf.open(svg)[0].rect.width), out, f"sura_frame_{name}")

    folder = root / "page-frames" / source
    kit = json.loads((folder / "meta.json").read_text("utf8"))["slices"]
    page = pymupdf.open(folder / "color.svg")[0].rect
    unit = page.height / 100 * kit["scale"]
    # Twice the size, so that the edges of a piece are not mixed with what is beside it.
    scale = 2 * BORDER_DEPTH / ((kit["outset"] + kit["inset"]) * unit)
    # The lower left corner, turned up: the upper ones may have a plaque beside them.
    left = (page.width - across(kit) * unit) / 2
    bottom = page.height - kit.get("plaque", kit)["outset"] * unit

    def cut(x0, y0, x1, y1, piece):
        clip = pymupdf.Rect(left + x0 * unit, bottom - y1 * unit, left + x1 * unit, bottom - y0 * unit)
        image = draw(folder / "color.svg", scale, clip).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        size = (round((x1 - x0) * unit * scale / 2), round((y1 - y0) * unit * scale / 2))
        save(image.resize(size, Image.Resampling.LANCZOS), out, f"page_border_{name}_{piece}")
        return size

    outer, axis = -kit["outset"], kit["axis"]
    # The corner has to hold the whole meeting of the two sides.
    if axis < kit["inset"]:
        axis += kit["repeat"] / 2
    corner = cut(outer, outer, axis, axis, "corner")
    side = cut(outer, axis, kit["inset"], axis + kit["repeat"], "side")
    print(name, "corner", corner, "side", side, flush=True)


def main(assets, header, res, *only):
    out = pathlib.Path(res) / "drawable-nodpi"
    out.mkdir(exist_ok=True)
    root = pathlib.Path(assets) / "assets"
    with concurrent.futures.ProcessPoolExecutor(4) as pool:
        for job in [pool.submit(build, *names, root, out) for names in NAMES.items()
                    if not only or names[1] in only]:
            job.result()
    image = Image.open(header).convert("RGBA")
    save(image.resize((HEADER_WIDTH, image.height * HEADER_WIDTH // image.width),
                      Image.Resampling.LANCZOS), out, "sura_frame_quran_android")


def across(kit):
    """The width of the printed border between its outer lines."""
    total = 2 * kit["axis"]
    for part in kit["printed"]["top"] if isinstance(kit["printed"]["top"], list) else []:
        total += part["plaque"] if isinstance(part, dict) else kit[
            "repeat" if part == "edge" else "repeat_short"]
    if isinstance(kit["printed"]["top"], int):
        total += kit["printed"]["top"] * kit["repeat"]
    return total


if __name__ == "__main__":
    main(*sys.argv[1:])
