import io
import json
import unittest
from unittest.mock import patch

from atlas_planner.server import PlannerFailure, RateLimiter, call_openai, validate_plan, SCHEMA


class PlannerValidationTests(unittest.TestCase):
    def test_open_app_plan_is_read_only_proposal(self):
        self.assertEqual(
            validate_plan({"action": "open_app", "app_name": "Chess.com", "reason": "Abrir aplicativo"}),
            {"action": "open_app", "app_name": "Chess.com", "reason": "Abrir aplicativo"},
        )

    def test_none_requires_empty_app(self):
        with self.assertRaises(PlannerFailure):
            validate_plan({"action": "none", "app_name": "YouTube", "reason": ""})

    def test_refuses_unapproved_action(self):
        with self.assertRaises(PlannerFailure):
            validate_plan({"action": "delete_file", "app_name": "", "reason": ""})

    def test_refuses_injected_or_extra_fields(self):
        with self.assertRaises(PlannerFailure):
            validate_plan({"action": "open_app", "app_name": "Maps", "reason": "", "shell": "run"})

    def test_rejects_control_characters(self):
        with self.assertRaises(PlannerFailure):
            validate_plan({"action": "open_app", "app_name": "Example\nApp", "reason": ""})

    def test_rejects_long_app_names(self):
        with self.assertRaises(PlannerFailure):
            validate_plan({"action": "open_app", "app_name": "A" * 81, "reason": ""})

    def test_schema_is_strict(self):
        self.assertEqual(set(SCHEMA["required"]), {"action", "app_name", "reason"})
        self.assertFalse(SCHEMA["additionalProperties"])

    def test_rate_limiter_limits_requests(self):
        limiter = RateLimiter(limit=2, window_seconds=60)
        self.assertTrue(limiter.allow())
        self.assertTrue(limiter.allow())
        self.assertFalse(limiter.allow())


class FakeResponse:
    def __init__(self, plan):
        self.data = json.dumps({
            "status": "completed",
            "output": [
                {"type": "message", "content": [
                    {"type": "output_text", "text": json.dumps(plan)}
                ]}
            ]
        }).encode("utf-8")

    def __enter__(self):
        return self

    def __exit__(self, *args):
        pass

    def read(self, size):
        return self.data[:size]


class ProviderTests(unittest.TestCase):
    @patch("atlas_planner.server.urlopen")
    def test_structured_api_request(self, urlopen):
        urlopen.return_value = FakeResponse({
            "action": "open_app", "app_name": "YouTube", "reason": "Pedido para abrir."
        })
        result = call_openai("abra o YouTube", api_key="dummy", model="test-model")
        self.assertEqual(result["app_name"], "YouTube")
        request = urlopen.call_args.args[0]
        body = json.loads(request.data)
        self.assertFalse(body["store"])
        self.assertEqual(body["text"]["format"]["type"], "json_schema")
        self.assertEqual(body["model"], "test-model")
        self.assertTrue(request.full_url.startswith("https://"))

    @patch("atlas_planner.server.urlopen")
    def test_backend_rejects_provider_action_not_allowed(self, urlopen):
        urlopen.return_value = FakeResponse({
            "action": "run_code", "app_name": "Test", "reason": ""
        })
        with self.assertRaises(PlannerFailure):
            call_openai("execute", api_key="dummy", model="test-model")


if __name__ == "__main__":
    unittest.main()
