
import re


def refine_dari(text, original_text, source_language):
    """
    Apply selected Afghan Dari terminology preferences.
    Protect the established name 'دانشگاه تهران'.
    """

    if source_language != "English":
        return text

    terminology = [
        (r"\buniversity\b", "دانشگاه", "پوهنتون"),
        (r"\bhospital\b", "بیمارستان", "شفاخانه"),
    ]

    for source_pattern, old_word, new_word in terminology:

        if re.search(source_pattern, original_text, re.IGNORECASE):

            if old_word == "دانشگاه":
                # Protect the established name.
                target_pattern = (
                    r"(?<!\w)دانشگاه(?!\s+تهران\b)(?!\w)"
                )

            else:
                # Apply ordinary terminology replacement.
                target_pattern = (
                    r"(?<!\w)" + re.escape(old_word) + r"(?!\w)"
                )

            text = re.sub(target_pattern, new_word, text)

    # Handle ordinary school terminology.
    ordinary_school = re.search(
        r"\bschool\b",
        original_text,
        re.IGNORECASE
    )

    special_context = re.search(
        r"\b(school of thought|religious school|Islamic school)\b",
        original_text,
        re.IGNORECASE
    )

    if ordinary_school and not special_context:
        text = re.sub(
            r"(?<!\w)مدرسه(?!\w)",
            "مکتب",
            text
        )


    # Normalize a known colloquial rain spelling
    # only when the English source discusses rain.
    rain_context = re.search(
        r"\brain(?:s|ing|ed)?\b",
        original_text,
        re.IGNORECASE
    )

    if rain_context:
        text = re.sub(
            r"(?<!\w)بارون(?!\w)",
            "باران",
            text
        )


    return text

    
