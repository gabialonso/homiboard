import unittest

from generate_tokens import generate


def token(**kwargs):
    return {"shape": {"radius_dp": {"value": 28, "status": "medido", **kwargs}}}


class GenerateTokensTest(unittest.TestCase):
    def test_measured_value(self):
        self.assertIn("const val SHAPE_RADIUS_DP = 28f\n", generate(token(), release=True))

    def test_color(self):
        source = generate({"panel": {"value": "#C01B1B1D", "status": "medido"}}, release=True)
        self.assertIn("const val PANEL = 0xC01B1B1D.toInt()\n", source)

    def test_list(self):
        source = generate({"rim": {"value": [0.4, 0.1], "status": "medido"}}, release=True)
        self.assertIn("val RIM = floatArrayOf(0.4f, 0.1f)\n", source)

    def test_pending_uses_marked_baseline_in_debug(self):
        source = generate(token(value=None, status="pendiente", baseline=12), release=False)
        self.assertIn("const val SHAPE_RADIUS_DP = 12f // PENDIENTE\n", source)

    def test_pending_fails_in_release(self):
        with self.assertRaisesRegex(ValueError, "shape.radius_dp"):
            generate(token(value=None, status="pendiente", baseline=12), release=True)

    def test_invalid_tokens_fail(self):
        for bad in (token(status="otro"), token(value=None), token(value="rojo"), token(value=None, status="pendiente"),
                    token(value=5, status="pendiente", baseline=5)):
            with self.subTest(bad), self.assertRaises(ValueError):
                generate(bad, release=False)


if __name__ == "__main__":
    unittest.main()
