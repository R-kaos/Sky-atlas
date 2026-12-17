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



class GatewayHttpTests(unittest.TestCase):
    def setUp(self):
        import threading
        from http.server import ThreadingHTTPServer
        from atlas_planner.server import PlannerHandler
        PlannerHandler.token = "x" * 40
        PlannerHandler.api_key = "test-key"
        PlannerHandler.model = "test-model"
        PlannerHandler.limiter = RateLimiter(limit=12)
        self.server = ThreadingHTTPServer(("127.0.0.1", 0), PlannerHandler)
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()

    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
        self.thread.join(timeout=5)

    def request(self, payload, token="x" * 40):
        from urllib.request import Request, urlopen
        from urllib.error import HTTPError
        data = json.dumps(payload).encode("utf-8")
        url = "http://127.0.0.1:" + str(self.server.server_port) + "/v1/plan"
        request = Request(url, data=data, method="POST", headers={
            "Authorization": "Bearer " + token,
            "Content-Type": "application/json",
        })
        try:
            with urlopen(request, timeout=3) as result:
                return result.status, json.loads(result.read())
        except HTTPError as error:
            return error.code, json.loads(error.read())

    @patch("atlas_planner.server.call_openai")
    def test_invalid_token_never_calls_openai(self, model):
        status, body = self.request({"command": "abra Chess.com"}, token="invalid")
        self.assertEqual(status, 401)
        model.assert_not_called()

    @patch("atlas_planner.server.call_openai")
    def test_authenticated_command_returns_plan_only(self, model):
        model.return_value = {"action": "open_app", "app_name": "Chess.com", "reason": "Pedido."}
        status, body = self.request({"command": "abra Chess.com"})
        self.assertEqual(status, 200)
        self.assertEqual(body["app_name"], "Chess.com")
        model.assert_called_once()
        self.assertEqual(model.call_args.args[0], "abra Chess.com")

    @patch("atlas_planner.server.call_openai")
    def test_extra_request_fields_are_rejected(self, model):
        status, body = self.request({"command": "abra Chess.com", "screenshot": "private"})
        self.assertEqual(status, 400)
        model.assert_not_called()

    @patch("atlas_planner.server.call_openai")
    def test_overlong_command_rejected(self, model):
        status, body = self.request({"command": "a" * 300})
        self.assertEqual(status, 400)
        model.assert_not_called()


if __name__ == "__main__":
    unittest.main()
