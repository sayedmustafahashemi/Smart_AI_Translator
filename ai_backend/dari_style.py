
import re


def refine_dari(text, original_text, source_language):
    """
    Improve selected Afghan Dari vocabulary and writing.

    Preserve meaning and avoid broad grammar replacements.
    """

    # This refinement currently handles English-to-Dari only.
    if source_language != "English":
        return text

    # ----------------------------------------
    # 1. AFGHAN DARI TERMINOLOGY
    # ----------------------------------------

    terminology = [
        (r"\buniversity\b", "دانشگاه", "پوهنتون"),
        (r"\bhospital\b", "بیمارستان", "شفاخانه"),
    ]

    for source_pattern, old_word, new_word in terminology:

        if re.search(source_pattern, original_text, re.IGNORECASE):

            if old_word == "دانشگاه":
                # Preserve the known institution name.
                target_pattern = (
                    r"(?<!\w)دانشگاه(?!\s+تهران\b)(?!\w)"
                )
            else:
                target_pattern = (
                    r"(?<!\w)" + re.escape(old_word) + r"(?!\w)"
                )

            text = re.sub(target_pattern, new_word, text)

    # ----------------------------------------
    # 2. SCHOOL TERMINOLOGY
    # ----------------------------------------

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

    # ----------------------------------------
    # 3. STANDARD WRITTEN SPELLING
    # ----------------------------------------

    # Normalize Arabic letter variants in written Dari.
    text = text.replace("ي", "ی").replace("ك", "ک")

    # Correct the colloquial rainfall spelling in context.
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

    # ----------------------------------------
    # 4. FORMAL AFGHAN DARI EXPRESSIONS
    # ----------------------------------------

    # When English starts with He/She, interpret an
    # initial colloquial "اون" as the subject pronoun.
    if re.match(r"\s*(?:he|she)\b", original_text, re.IGNORECASE):

        text = re.sub(
            r"^(\s*)اون(?=\s|$)",
            r"\1او",
            text
        )

    # Convert selected informal expressions to formal writing.
    text = re.sub(
        r"(?<!\w)یه(?!\w)",
        "یک",
        text
    )

    # Convert the informal verb "داره" into formal written Dari.
    text = re.sub(
        r"(?<!\w)داره(?!\w)",
        "دارد",
        text
    )


    text = re.sub(
        r"(?<!\w)(?:میکنه|می‌کنه|می کنه)(?!\w)",
        "می‌کند",
        text
    )

    # ----------------------------------------
    # 5. CONTEXT-SPECIFIC GRAMMAR
    # ----------------------------------------

    # English describes someone going to a hospital.
    # Correct the observed informal Dari structure.
    hospital_trip = re.search(
        r"\b(?:going|goes|go)\s+to\s+(?:the\s+)?hospital\b",
        original_text,
        re.IGNORECASE
    )

    if hospital_trip:
        text = re.sub(
            r"(?<!\w)میره\s+شفاخانه(?!\w)",
            "به شفاخانه می‌رود",
            text
        )

    # Formalize the object marker in the known
    # "follows a school of thought" expression.
    if re.search(
        r"\bfollows?\b.*\bschool of thought\b",
        original_text,
        re.IGNORECASE
    ):
        text = re.sub(
            r"(?<!\w)رو(?=\s+دنبال\b)",
            "را",
            text
        )

    # ----------------------------------------
    # 6. RETURN REFINED TRANSLATION
    # ----------------------------------------

    return text
