
import re


# Prepare the intended meaning before AI translation.
def prepare_meaning(text, source_language):

    # Process English idioms before sending text to NLLB.
    if source_language == "English":

        # Recognize the present-tense expression.
        present_pattern = r"\b(?:it's|it’s|it is) raining cats and dogs\b"

        # Replace the expression with its real meaning.
        text = re.sub(
            present_pattern,
            "it is raining very heavily",
            text,
            flags=re.IGNORECASE
        )

        # Recognize the same idiom in the past tense.
        past_pattern = r"\bit was raining cats and dogs\b"

        # Preserve the past tense and the original context.
        text = re.sub(
            past_pattern,
            "it was raining very heavily",
            text,
            flags=re.IGNORECASE
        )

    # Return the processed sentence to our NLLB engine.
    return text
