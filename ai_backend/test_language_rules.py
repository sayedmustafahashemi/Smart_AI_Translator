
import unittest

from meaning_processor import prepare_meaning
from dari_style import refine_dari


class LanguageRulesTests(unittest.TestCase):

    def test_present_idiom(self):
        result = prepare_meaning(
            "It's raining cats and dogs.",
            "English"
        )
        self.assertEqual(
            result,
            "it is raining very heavily."
        )

    def test_past_idiom(self):
        result = prepare_meaning(
            "It was raining cats and dogs yesterday.",
            "English"
        )
        self.assertEqual(
            result,
            "it was raining very heavily yesterday."
        )

    def test_real_cats_and_dogs(self):
        text = "The cats and dogs are playing in the rain."
        self.assertEqual(
            prepare_meaning(text, "English"),
            text
        )

    def test_university_dari(self):
        result = refine_dari(
            "من در دانشگاه درس می‌خوانم.",
            "I study at the university.",
            "English"
        )
        self.assertIn("پوهنتون", result)

    def test_hospital_dari(self):
        result = refine_dari(
            "او به بیمارستان می‌رود.",
            "She is going to the hospital.",
            "English"
        )
        self.assertIn("شفاخانه", result)

    def test_university_of_tehran(self):
        result = refine_dari(
            "دانشگاه تهران مشهور است.",
            "The University of Tehran is famous.",
            "English"
        )
        self.assertEqual(
            result,
            "دانشگاه تهران مشهور است."
        )

    def test_ordinary_school(self):
        result = refine_dari(
            "اطفال به مدرسه می‌روند.",
            "The children go to school.",
            "English"
        )
        self.assertIn("مکتب", result)

    def test_school_of_thought(self):
        result = refine_dari(
            "او از یک مدرسه فکری پیروی می‌کند.",
            "He follows a school of thought.",
            "English"
        )
        self.assertIn("مدرسه فکری", result)

    def test_rain_spelling(self):
        result = refine_dari(
            "دیروز بارون زیاد بود.",
            "It was raining yesterday.",
            "English"
        )
        self.assertIn("باران", result)

    def test_other_source_unchanged(self):
        text = "دانشگاه تهران مشهور است."
        result = refine_dari(
            text,
            "دا یو پوهنتون دی.",
            "Pashto"
        )
        self.assertEqual(result, text)


if __name__ == "__main__":
    unittest.main(verbosity=2)
