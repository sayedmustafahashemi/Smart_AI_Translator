
import csv
import time
from pathlib import Path
from translation_engine import translate_text


# Sentences for testing translation accuracy.
# Each test contains: source, target, input, expected meaning, category.
TESTS = [
    ("English", "Dari", "Good morning",
     "صبح بخیر", "Basic greeting"),

    ("English", "Pashto", "Hello, how are you?",
     "سلام، تاسو څنګه یاست؟", "Basic greeting"),

    ("Dari", "English", "سلام، حال شما چطور است؟",
     "Hello, how are you?", "Basic greeting"),

    ("Dari", "Pashto", "سلام، حال شما چطور است؟",
     "سلام، تاسو څنګه یاست؟", "Basic greeting"),

    ("Pashto", "English", "سلام، تاسو څنګه یاست؟",
     "Hello, how are you?", "Basic greeting"),

    ("Pashto", "Dari", "سلام، تاسو څنګه یاست؟",
     "سلام، شما چطور هستید؟", "Basic greeting"),

    ("English", "Dari", "It's raining cats and dogs.",
     "باران بسیار شدید می‌بارد.", "Present idiom"),

    ("English", "Pashto", "It's raining cats and dogs.",
     "ډېر سخت باران اوري.", "Present idiom"),

    ("English", "Dari", "It was raining cats and dogs yesterday.",
     "دیروز باران بسیار شدید می‌بارید.", "Past-tense idiom"),

    ("English", "Pashto", "It was raining cats and dogs yesterday.",
     "پرون ډېر سخت باران ورېده.", "Past-tense idiom"),

    ("English", "Dari", "The cats and dogs are playing in the rain.",
     "پشک‌ها و سگ‌ها در باران بازی می‌کنند.", "Literal context"),

    ("English", "Pashto", "The cats and dogs are playing in the rain.",
     "پیشوګانې او سپي په باران کې لوبې کوي.", "Literal context"),

    ("Dari", "English", "دلم شکست.",
     "I was heartbroken.", "Dari expression"),

    ("Pashto", "English", "زړه مې مات شو.",
     "I was heartbroken.", "Pashto expression")

     
]


# Additional tests for Afghan Dari quality.
TESTS.extend([

    ("English", "Dari",
     "I study at the university.",
     "من در پوهنتون درس می‌خوانم.",
     "Afghan Dari vocabulary"),

    ("English", "Dari",
     "She is going to the hospital.",
     "او به شفاخانه می‌رود.",
     "Afghan Dari grammar"),

    ("English", "Dari",
     "The children are going to school.",
     "کودکان به مکتب می‌روند.",
     "Afghan Dari vocabulary"),

    ("English", "Dari",
     "The University of Tehran is famous.",
     "دانشگاه تهران مشهور است.",
     "Proper name protection"),

    ("English", "Dari",
     "He follows a school of thought.",
     "او از یک مکتب فکری پیروی می‌کند.",
     "Context preservation"),

    ("English", "Dari",
     "This university is near the hospital.",
     "این پوهنتون نزدیک شفاخانه است.",
     "Multiple terminology corrections")

])


# Context-awareness tests: idiomatic vs literal meanings.
TESTS.extend([

    ("English", "Dari",
     "This exam is a piece of cake.",
     "این امتحان بسیار آسان است.",
     "Unseen English idiom"),

    ("English", "Pashto",
     "This exam is a piece of cake.",
     "دا ازموینه ډېره آسانه ده.",
     "Unseen English idiom"),

    ("English", "Dari",
     "She ate a piece of cake.",
     "او یک تکه کیک خورد.",
     "Literal expression"),

    ("English", "Pashto",
     "She ate a piece of cake.",
     "هغې د کیک یوه ټوټه وخوړه.",
     "Literal expression"),

])


# Pashto tense-preservation regression tests.
TESTS.extend([
    ("English", "Pashto",
     "She is reading a book now.",
     "هغه اوس یو کتاب لولي.",
     "Present continuous"),

    ("English", "Pashto",
     "She was reading a book yesterday.",
     "هغې پرون یو کتاب لوسته.",
     "Past continuous"),

    ("English", "Pashto",
     "She will read a book tomorrow.",
     "هغه به سبا یو کتاب ولولي.",
     "Future tense"),
])


# Store all evaluation results.
results = []

# Measure the translation time for each sentence.
for number, (source, target, sentence, expected, category) in enumerate(
        TESTS, start=1):

    print(f"\nTEST {number}/{len(TESTS)}: {source} → {target}")
    print("Category:", category)
    print("Input:", sentence)

    start_time = time.perf_counter()

    try:
        # Send the sentence to our existing NLLB engine.
        translated = translate_text(sentence, source, target)

        # Measure translation processing time.
        elapsed = time.perf_counter() - start_time

        print("Expected meaning:", expected)
        print("AI translation:", translated)
        print(f"Time: {elapsed:.2f} seconds")

        status = "Completed"

    except Exception as error:
        # Record errors without stopping the other tests.
        elapsed = time.perf_counter() - start_time
        translated = str(error)
        status = "Error"

        print("Error:", error)

    # Save each result for later human evaluation.
    results.append([
        category,
        source,
        target,
        sentence,
        expected,
        translated,
        round(elapsed, 2),
        status,
        "",
        ""
    ])


# Save the results as a CSV file beside this script.
output_file = Path(__file__).resolve().parent / "translation_evaluation.csv"

with open(output_file, "w", newline="", encoding="utf-8-sig") as file:

    writer = csv.writer(file)

    writer.writerow([
        "Category",
        "Source Language",
        "Target Language",
        "Input Sentence",
        "Expected Meaning",
        "Actual AI Translation",
        "Processing Time (seconds)",
        "Status",
        "Human Review",
        "Notes"
    ])

    writer.writerows(results)


# Show the average processing time.
successful = [row[6] for row in results if row[7] == "Completed"]

if successful:
    average = sum(successful) / len(successful)
    print(f"\nAverage translation time: {average:.2f} seconds")

print("\nEvaluation finished.")
print("Results saved to:", output_file)
