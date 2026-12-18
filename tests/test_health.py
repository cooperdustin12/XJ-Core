import unittest
from backend.diagnostics.xjcore import codes,signals
class Health(unittest.TestCase):
    def test_dtc(self):
        self.assertEqual(codes('43 03 00 03 06 01 32','03'),['P0132','P0300','P0306'])
        self.assertEqual(codes('47 00 00 00 00 00 00','07'),[])
        for raw in ['NO DATA','43 03','47 03 01','']:
            self.assertIsNone(codes(raw,'03'))
    def test_signals(self):
        self.assertEqual(signals[14][2](128),0)
        self.assertEqual(signals[4][2](255),100)
