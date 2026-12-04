import importlib.util
import unittest


spec = importlib.util.spec_from_file_location("synonyms", "tools/synonyms.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class SynonymNormalizationTest(unittest.TestCase):
    def test_case_and_yo_normalization(self):
        self.assertEqual(module.clean("  Ёлка   КРАСИВАЯ "), "елка красивая")

    def test_empty_values(self):
        self.assertEqual(module.clean("   "), "")


if __name__ == "__main__":
    unittest.main()
