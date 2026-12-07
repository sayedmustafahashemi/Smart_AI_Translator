
# Verified vocabulary entries for language learning.
# Initial test data. We will expand this later.

VOCABULARY_ENTRIES = {
    ("English", "beautiful"): {
        "word_type": "Adjective",
        "grammar_notes": (
            "An adjective describes a noun. "
            "Beautiful describes something attractive or pleasant."
        ),
        "translations": {
            "Dari": "زیبا",
            "Pashto": "ښکلی"
        },
        "example_sentence": "She has a beautiful garden.",
        "example_translations": {
            "Dari": "او یک باغ زیبا دارد.",
            "Pashto": "هغه یو ښکلی بڼ لري."
        }
    }
}


def find_vocabulary(word, source_language):
    """Find a reviewed entry for an exact vocabulary word."""

    if not word or not source_language:
        return None

    key = (
        source_language,
        word.strip().casefold()
    )

    return VOCABULARY_ENTRIES.get(key)
