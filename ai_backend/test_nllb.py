from pathlib import Path
import ctranslate2
import sentencepiece as spm


# Find the downloaded AI model.
MODEL_DIR = Path(__file__).resolve().parent / "models" / "nllb-600m-int8"

# Load the tokenizer.
tokenizer = spm.SentencePieceProcessor(
    model_file=str(MODEL_DIR / "sentencepiece.bpe.model")
)

# Load the NLLB translation model on the CPU.
translator = ctranslate2.Translator(
    str(MODEL_DIR),
    device="cpu",
    compute_type="int8",
    inter_threads=1,
    intra_threads=2
)


# Our first test sentence.
text = "Hello, how are you?"

# NLLB language codes.!!!!!!!!!!

#source_language = "eng_Latn"  # English
#target_language = "prs_Arab"  # Dari
#target_language = "pbt_Arab"  # Pashto


#pashto to english!!!!!!!!!
#text = "سلام، تاسو څنګه یاست؟"
#source_language = "pbt_Arab"  # Pashto
#target_language = "eng_Latn"  # English


#Dari to English!!!!!!!!!!!
#text = "سلام، حال شما چطور است؟"
#source_language = "prs_Arab"  # Dari
#target_language = "eng_Latn"  # English


#Dari to Pashto!!!!!!!!!!!
#text = "سلام، حال شما چطور است?"
#source_language = "prs_Arab"  # Dari
#target_language = "pbt_Arab"  # Pashto



text = "سلام، تاسو څنګه یاست؟"

source_language = "pbt_Arab"  # Pashto
target_language = "prs_Arab"  # Dari


# Convert the sentence into tokens.
tokens = (
    [source_language]
    + tokenizer.encode(text, out_type=str)
    + ["</s>"]
)

# Generate the translation.
results = translator.translate_batch(
    [tokens],
    target_prefix=[[target_language]],
    beam_size=2,
    max_decoding_length=96
)

# Remove special tokens from the generated result.
output_tokens = results[0].hypotheses[0]

clean_tokens = [
    token for token in output_tokens
    if token not in [target_language, "</s>", "<s>"]
]

# Convert the tokens into readable text.
translated_text = tokenizer.decode(clean_tokens)


print("Target language used:", target_language)
print("Raw AI output:", output_tokens)


print("Original:", text)
print("Translation:", translated_text)


