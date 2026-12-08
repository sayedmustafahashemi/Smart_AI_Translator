from nltk.corpus import wordnet as wn

# Convert WordNet codes into understandable word types.
WORD_TYPES = {
    "n": "Noun",
    "v": "Verb",
    "a": "Adjective",
    "s": "Adjective",
    "r": "Adverb"
}


def analyze_english_word(word):
    word = word.strip()

    if not word:
        return []

    # Find possible meanings of the English word.
    synsets = wn.synsets(word)

    meanings = []

    # Examine up to five possible meanings.
    for synset in synsets[:5]:

        word_type = WORD_TYPES.get(
            synset.pos(),
            "Unknown"
        )

        definition = synset.definition()

        # Some meanings include example sentences.
        examples = synset.examples()

        meanings.append({
            "word_type": word_type,
            "definition": definition,
            "example_sentence": (
                examples[0] if examples else None
            )
        })

    return meanings


# Test only when running this file directly.
if __name__ == "__main__":

    for word in ["appear", "book", "learn", "translation"]:

        print("\nWORD:", word)

        results = analyze_english_word(word)

        for result in results[:2]:
            print("Type:", result["word_type"])
            print("Definition:", result["definition"])
            print("Example:", result["example_sentence"])
