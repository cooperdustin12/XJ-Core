import unittest
from backend.diagnostics.xjcore import payload, signals
class Parser(unittest.TestCase):
    def test_echo(self):
        self.assertEqual(payload('010C\r41 0C 0C 80\r',12,2),bytes([12,128]))
    def test_trim(self):
        self.assertEqual(signals[6][2](128),0)
    def test_wrong_pid(self):
        self.assertIsNone(payload('410D80',5,1))
    def test_conflict(self):
        with self.assertRaises(ValueError):
            payload('410D20\r410D21',13,1)
