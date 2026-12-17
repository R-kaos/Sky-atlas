import test from "node:test";
import assert from "node:assert/strict";
import worker, { validatePlan } from "../src/index.mjs";

const origin = "https://atlas-sky-free-ai.example.workers.dev/v1/plan";
const env = (model = { response: { action: "open_app", app_name: "Chess.com", reason: "Pedido." } }) => {
  const ai = {
    lastRequest: null,
    run: async (_id, req) => {
      ai.lastRequest = req;
      return model;
    }
  };
  return { ATLAS_CLIENT_TOKEN: "a".repeat(40), AI: ai };
};
const req = (payload = { command: "Você pode abrir Chess.com?" }, token = "a".repeat(40)) =>
  new Request(origin, {
    method: "POST",
    headers: { "authorization": "Bearer " + token, "content-type": "application/json" },
    body: JSON.stringify(payload)
  });

test("accepts a safe read-only proposal", () => {
  assert.deepEqual(validatePlan({ action: "open_app", app_name: " Chess.com ", reason: "Abrir" }),
    { action: "open_app", app_name: "Chess.com", reason: "Abrir" });
});
test("rejects unexpected actions and extra fields", () => {
  assert.equal(validatePlan({ action: "delete", app_name: "Chess", reason: "" }), null);
  assert.equal(validatePlan({ action: "open_app", app_name: "Chess", reason: "", hidden: "yes" }), null);
});
test("no-op cannot contain an app", () => {
  assert.equal(validatePlan({ action: "none", app_name: "Chess", reason: "" }), null);
});
test("rejects control characters and oversized app", () => {
  assert.equal(validatePlan({ action: "open_app", app_name: "A\nB", reason: "" }), null);
  assert.equal(validatePlan({ action: "open_app", app_name: "A".repeat(81), reason: "" }), null);
});
test("rejects missing token without asking model", async () => {
  let calls = 0;
  const fake = env();
  fake.AI.run = async () => { calls++; return null; };
  const result = await worker.fetch(req(undefined, "wrong"), fake);
  assert.equal(result.status, 401);
  assert.equal(calls, 0);
});
test("rejects extra command fields", async () => {
  const result = await worker.fetch(req({ command: "abrir Maps", screenshot: "private" }), env());
  assert.equal(result.status, 400);
});
test("rejects missing secret", async () => {
  const result = await worker.fetch(req(), { AI: { run: () => ({}) } });
  assert.equal(result.status, 503);
});
test("returns a valid plan without sending app inventory", async () => {
  const fake = env();
  const result = await worker.fetch(req(), fake);
  assert.equal(result.status, 200);
  const json = await result.json();
  assert.deepEqual(Object.keys(json).sort(), ["action", "app_name", "reason"]);
  assert.equal(json.app_name, "Chess.com");
  assert.equal(fake.AI.lastRequest.messages[1].content, "Você pode abrir Chess.com?");
});
test("rejects malformed model output", async () => {
  const fake = env({ response: '{"action":"run_shell","app_name":"x","reason":""}' });
  const result = await worker.fetch(req(), fake);
  assert.equal(result.status, 502);
});
test("catches cloud quota or model errors", async () => {
  const fake = env();
  fake.AI.run = async () => { throw new Error("private service error"); };
  const result = await worker.fetch(req(), fake);
  assert.equal(result.status, 503);
  assert.deepEqual(await result.json(), { error: "ai_unavailable_or_quota_exhausted" });
});
test("does not accept GET requests", async () => {
  const result = await worker.fetch(new Request(origin), env());
  assert.equal(result.status, 404);
});
