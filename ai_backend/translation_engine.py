
from pathlib import Path
import ctranslate2
import sentencepiece as spm
from pathlib import Path
import ctranslate2
import sentencepiece as spm
from meaning_processor import prepare_meaning

from meaning_processor import prepare_meaning

from dari_style import refine_dari



# Locate our downloaded AI model.
MODEL_DIR = Path(__file__).resolve().parent / "models" / "nllb-600m-int8"

# Map app language names to NLLB language codes.
LANGUAGE_CODES = {
    "English": "eng_Latn",
    "Dari": "prs_Arab",
    "Pashto": "pbt_Arab"
}

# Load the tokenizer.
tokenizer = spm.SentencePieceProcessor(
    model_file=str(MODEL_DIR / "sentencepiece.bpe.model")
)

# Load the AI model once.
translator = ctranslate2.Translator(
    str(MODEL_DIR),
    device="cpu",
    compute_type="int8",
    inter_threads=1,
    intra_threads=2
)


def translate_text(text, source_language, target_language):
    

    

    source_code = LANGUAGE_CODES[source_language]
    target_code = LANGUAGE_CODES[target_language]


    # Prepare the intended meaning before translation.

    original_text = text
    text = prepare_meaning(text, source_language)



    # Convert input text into model tokens.
    tokens = (
        [source_code]
        + tokenizer.encode(text, out_type=str)
        + ["</s>"]
    )

    # Translate using NLLB.
    results = translator.translate_batch(
        [tokens],
        target_prefix=[[target_code]],
        beam_size=2,
        max_decoding_length=96
    )

    # Remove special tokens from the output.
    output_tokens = results[0].hypotheses[0]

    clean_tokens = [
        token for token in output_tokens
        if token not in [target_code, "</s>", "<s>"]
    ]

    # Return readable translated text.
    
    translated_text = tokenizer.decode(clean_tokens)

    if target_language == "Dari":
        translated_text = refine_dari(
        translated_text,
        original_text,
        source_language
    )

    return translated_text

