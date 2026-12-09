
from fastapi import FastAPI
from pydantic import BaseModel
from typing import Literal

# Our existing NLLB AI translation engine.
from translation_engine import translate_text

# Our verified vocabulary dictionary.
from vocabulary_lexicon import find_vocabulary

# Our automatic English vocabulary analyzer.
from vocabulary_analyzer import analyze_english_word

import re
from nltk.corpus import wordnet as wn


app = FastAPI(title="Smart AI Translator API")


# Welcome message.
@app.get("/")
def home():
    return {
        "message": "Welcome to Smart AI Translator API"
    }


# Check whether the backend is running.
@app.get("/health")
def health():
    return {
        "status": "ok",
        "model_loaded": True
    }


# Define the information Android sends to FastAPI.
class TranslationRequest(BaseModel):
    text: str
    source_language: Literal["English", "Dari", "Pashto"]
    target_language: Literal["English", "Dari", "Pashto"]


# ---------------------------------------------------
# TEXT TRANSLATION
# Keep our existing NLLB translation logic unchanged.
# ---------------------------------------------------


@app.post("/translate")
def translate(request: TranslationRequest):

    original_text = request.text
    word = original_text.strip()

    verified_translation = None

    # 1. Check verified dictionary entries for single
    # English words only, not sentences or idioms.
    if (
        request.source_language == "English"
        and request.target_language in ("Dari", "Pashto")
        and word.isascii()
        and word.isalpha()
    ):

        entry = find_vocabulary(word, "English")

        if entry is not None:
            verified_translation = entry["translations"].get(
                request.target_language
            )

    # 2. Prefer a verified translation when available.
    if verified_translation is not None:
        translated_text = verified_translation

    else:
        # 3. Keep our existing NLLB AI translation engine.
        # This still handles sentences, idioms and other words.
        translated_text = translate_text(
            original_text,
            request.source_language,
            request.target_language
        )

    # 4. Preserve our existing Android response format.
    return {
        "status": "success",
        "source_language": request.source_language,
        "target_language": request.target_language,
        "original_text": original_text,
        "translated_text": translated_text
    }


    translated_text = translate_text(
        request.text,
        request.source_language,
        request.target_language
    )

    return {
        "status": "success",
        "source_language": request.source_language,
        "target_language": request.target_language,
        "original_text": request.text,
        "translated_text": translated_text
    }


# ---------------------------------------------------
# VOCABULARY LEARNING
# Translation, grammar, and example sentences.
# ---------------------------------------------------

@app.post("/vocabulary-details")
def vocabulary_details(request: TranslationRequest):

    word = request.text.strip()

    # 1. Check for empty input.
    if not word:
        return {
            "status": "error",
            "message": "Please enter a word."
        }

    # 2. Search our verified vocabulary lexicon.
    entry = find_vocabulary(
        word,
        request.source_language
    )

    # 3. Use verified information when available.
    if entry is not None:

        verified_translation = entry["translations"].get(
            request.target_language
        )

        if verified_translation is not None:

            return {
                "status": "success",
                "original_text": word,
                "translated_text": verified_translation,
                "word_type": entry["word_type"],
                "grammar_notes": entry["grammar_notes"],
                "example_sentence": entry["example_sentence"],
                "example_translation": (
                    entry["example_translations"].get(
                        request.target_language
                    )
                )
            }

    # 4. If no verified entry exists, use NLLB.
    translated_word = translate_text(
        word,
        request.source_language,
        request.target_language
    )

    # Initially, learning information is unavailable.
    word_type = None
    grammar_notes = None
    example_sentence = None
    example_translation = None

    # 5. Analyze only single English words.
    if (
        request.source_language == "English"
        and len(word.split()) == 1
    ):

        meanings = analyze_english_word(word)

        if meanings:

            # Identify the grammatical category.
            word_type = meanings[0]["word_type"]

            grammar_guides = {
                "Noun": "A noun names a person, place, thing, or idea.",
                "Verb": "A verb expresses an action, event, or state.",
                "Adjective": "An adjective describes a noun.",
                "Adverb": "An adverb modifies a verb, adjective, or another adverb."
            }

            # Convert word types to WordNet codes.
            pos_codes = {
                "Noun": "n",
                "Verb": "v",
                "Adjective": "a",
                "Adverb": "r"
            }

            pos = pos_codes.get(word_type)

            # Start with the first possible meaning.
            chosen_meaning = meanings[0]

            # 6. Find an example containing the word
            # or an inflected form, such as appear/appeared.
            if pos:

                root = (
                    wn.morphy(word.lower(), pos)
                    or word.lower()
                )

                for meaning in meanings:

                    if meaning["word_type"] != word_type:
                        continue

                    example = meaning.get("example_sentence")

                    if not example:
                        continue

                    # Extract words from the example.
                    tokens = re.findall(
                        r"[A-Za-z]+",
                        example
                    )

                    matches = any(
                        (
                            wn.morphy(token.lower(), pos)
                            or token.lower()
                        ) == root
                        for token in tokens
                    )

                    if matches:
                        chosen_meaning = meaning
                        example_sentence = example
                        break

            # 7. Prepare a simple grammar explanation.
            grammar_rule = grammar_guides.get(
                word_type,
                ""
            )

            grammar_notes = (
                grammar_rule
                + " One possible meaning: "
                + chosen_meaning["definition"]
            ).strip()

            # 8. Translate the example sentence.
            if example_sentence:

                if request.target_language == "English":
                    example_translation = example_sentence

                else:
                    try:
                        example_translation = translate_text(
                            example_sentence,
                            "English",
                            request.target_language
                        )

                    except Exception as error:
                        print(
                            "Example translation error:",
                            error
                        )

    # 9. Return the information to Android.
    return {
        "status": "success",
        "original_text": word,
        "translated_text": translated_word,
        "word_type": word_type,
        "grammar_notes": grammar_notes,
        "example_sentence": example_sentence,
        "example_translation": example_translation
    }
