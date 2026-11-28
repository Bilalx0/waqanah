#!/usr/bin/env python3
"""Waqanah: build app/src/main/res/raw/short_ayahs.json from Al Quran Cloud.

Run from the repository root:   python3 tools/gen_short_ayahs.py
Needs internet. Python 3.8+, standard library only.

Keeps ayahs whose Arabic text has MIN_WORDS..MAX_WORDS words.
The whole download is checked first: 114 surahs, the official ayah count
of every surah, 6236 ayahs in total, for both the Arabic and the English edition.
"""
import hashlib
import json
import os
import sys
import unicodedata
import urllib.request

BASE_URL = "https://api.alquran.cloud/v1/quran/"
AR_EDITION = "quran-uthmani"
EN_EDITION = "en.sahih"
MIN_WORDS = 4        # drops the single-letter openings and one-word ayahs
MAX_WORDS = 20       # "short ayah" limit; change here if you want shorter
EXCLUDE = {(1, 1)}   # the Bismillah itself, not a good "ayah of the day"
OUT_PATH = "app/src/main/res/raw/short_ayahs.json"

# Official ayah count of each of the 114 surahs (sum = 6236).
AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
    123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
    34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
    54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
    60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
    14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
    28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
    29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
    15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
    11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
    5, 4, 5, 6,
]
TOTAL_AYAHS = 6236

# The word "bismi" without diacritics: ba, seen, meem.
BISMI = "\u0628\u0633\u0645"


def fetch_surahs(edition):
    req = urllib.request.Request(
        BASE_URL + edition, headers={"User-Agent": "waqanah-tool/1.0"}
    )
    with urllib.request.urlopen(req, timeout=120) as resp:
        body = json.loads(resp.read().decode("utf-8"))
    if body.get("code") != 200:
        sys.exit("API error for %s: %s" % (edition, body.get("status")))
    return body["data"]["surahs"]


def check_structure(surahs, label):
    if len(surahs) != 114:
        sys.exit("%s: expected 114 surahs, got %d" % (label, len(surahs)))
    total = 0
    for i, surah in enumerate(surahs):
        ayahs = surah["ayahs"]
        if surah["number"] != i + 1:
            sys.exit("%s: surah at position %d is numbered %s" % (label, i + 1, surah["number"]))
        if len(ayahs) != AYAH_COUNTS[i]:
            sys.exit("%s: surah %d has %d ayahs, expected %d" % (label, i + 1, len(ayahs), AYAH_COUNTS[i]))
        for j, ayah in enumerate(ayahs):
            if ayah["numberInSurah"] != j + 1:
                sys.exit("%s: surah %d ayah order broken at %d" % (label, i + 1, j + 1))
            if not ayah["text"].strip():
                sys.exit("%s: surah %d ayah %d is empty" % (label, i + 1, j + 1))
        total += len(ayahs)
    if total != TOTAL_AYAHS:
        sys.exit("%s: expected %d ayahs in total, got %d" % (label, TOTAL_AYAHS, total))


def strip_marks(text):
    return "".join(c for c in text if unicodedata.category(c) != "Mn")


def real_words(tokens):
    # A token counts as a word only if it contains an Arabic letter,
    # so stand-alone pause signs and ornaments are not counted.
    return [t for t in tokens if any(unicodedata.category(c) == "Lo" for c in t)]


def strip_basmala(surah_no, ayah_no, tokens):
    # Some editions glue the Bismillah in front of ayah 1 of every surah
    # except Al-Fatiha and At-Tawbah. Remove it (4 words) if present.
    if (
        ayah_no == 1
        and surah_no not in (1, 9)
        and len(tokens) > 4
        and strip_marks(tokens[0]) == BISMI
    ):
        return tokens[4:], True
    return tokens, False


def main():
    if not os.path.isdir("app/src/main"):
        sys.exit("Run this from the repository root (the folder that contains app/).")

    print("Downloading Arabic (%s) ..." % AR_EDITION)
    ar = fetch_surahs(AR_EDITION)
    print("Downloading English (%s) ..." % EN_EDITION)
    en = fetch_surahs(EN_EDITION)
    check_structure(ar, AR_EDITION)
    check_structure(en, EN_EDITION)
    print("Structure OK: 114 surahs, %d ayahs, counts match for both editions." % TOTAL_AYAHS)

    out = []
    stripped = 0
    for s_idx, (s_ar, s_en) in enumerate(zip(ar, en)):
        s_no = s_idx + 1
        for a_idx, (x_ar, x_en) in enumerate(zip(s_ar["ayahs"], s_en["ayahs"])):
            a_no = a_idx + 1
            if (s_no, a_no) in EXCLUDE:
                continue
            tokens, was_stripped = strip_basmala(s_no, a_no, x_ar["text"].split())
            if was_stripped:
                stripped += 1
            n_words = len(real_words(tokens))
            if MIN_WORDS <= n_words <= MAX_WORDS:
                out.append({
                    "s": s_no,
                    "a": a_no,
                    "ar": " ".join(tokens),
                    "en": x_en["text"].strip(),
                })

    if not out:
        sys.exit("No ayahs selected; something is wrong with the download.")

    data = json.dumps(out, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "wb") as f:
        f.write(data)

    print("")
    print("Bismillah prefixes stripped from ayah 1: %d (about 112 means the source adds it, 0 means it does not)" % stripped)
    print("Words per ayah kept: %d..%d" % (MIN_WORDS, MAX_WORDS))
    print("Ayahs selected: %d of %d" % (len(out), TOTAL_AYAHS))
    print("File: %s  (%d bytes)" % (OUT_PATH, len(data)))
    print("SHA-256: %s" % hashlib.sha256(data).hexdigest())
    for want in ((112, 1), (94, 5)):
        for item in out:
            if (item["s"], item["a"]) == want:
                print("Sample %d:%d  %s  |  %s" % (want[0], want[1], item["ar"], item["en"]))
                break


if __name__ == "__main__":
    main()
