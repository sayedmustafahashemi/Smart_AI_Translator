from fastapi import FastAPI     #defines the structure of information our API accepts.
from pydantic import BaseModel   #- limits the language choices to English, Dari, and Pashto.
from typing import Literal
from translation_engine import translate_text
from vocabulary_lexicon import find_vocabulary



app = FastAPI(title="Smart AI Translator API")

#create an address for welcome message , appear in web
@app.get("/")
def home(): #define the function to respond to address
    return {
        "message": "Welcome to Smart AI Translator API"
    }


@app.get("/health") #create address, is server is working or not
def health():
    return {
        "status": "ok",
        "model_loaded": True
    }

class TranslationRequest(BaseModel): #defines the data our Android app must send.
    text: str
    source_language: Literal["English", "Dari", "Pashto"]
    target_language: Literal["English", "Dari", "Pashto"]



@app.post("/translate")
def translate(request: TranslationRequest):

    # Send the sentence to our real NLLB AI model.
    translated_text = translate_text(
        request.text,
        request.source_language,
        request.target_language
    )

    # Return the real AI translation.
    return {
        "status": "success",
        "source_language": request.source_language,
        "target_language": request.target_language,
        "original_text": request.text,
        "translated_text": translated_text
    }


# Vocabulary Grammar & Example Sentences
# Step 1: Test with one verified English example.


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

    # 4. If no verified translation exists,
    # use our existing NLLB AI model.
    translated_word = translate_text(
        word,
        request.source_language,
        request.target_language
    )

    # 5. Do not invent grammar information.
    return {
        "status": "success",
        "original_text": word,
        "translated_text": translated_word,
        "word_type": None,
        "grammar_notes": None,
        "example_sentence": None,
        "example_translation": None
    }




