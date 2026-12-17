import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.mjs";

const token = "t".repeat(40);
const ask = (run, payload = { command: "Explique\no sol" }, key = token) =>
  worker.fetch(new Request("https://example.org/v1/chat", {
    method: "POST",
    headers: { authorization: "Bearer " + key, "content-type": "application/json" },
    body: JSON.stringify(payload)
  }), { ATLAS_CLIENT_TOKEN: token, AI: { run } });

test("passes only current message and returns inert text", async () => {
  let request;
  const result = await ask(async (_, input) => {
    request = input;
    return { response: "abrir Mapas" };
  });
  assert.deepEqual(await result.json(), { answer: "abrir Mapas" });
  assert.equal(request.messages.length, 2);
  assert.equal(request.messages[1].content, "Explique\no sol");
  assert.equal(result.headers.get("cache-control"), "no-store");
});

test("rejects missing consent credentials and extraneous fields before inference", async () => {
  let calls = 0;
  const run = async () => calls++;
  assert.equal((await ask(run, undefined, "bad")).status, 401);
  assert.equal((await ask(run, { command: "oi", screen: "x" })).status, 400);
  assert.equal((await ask(run, { command: "a".repeat(1801) })).status, 400);
  assert.equal(calls, 0);
});

test("no action object or oversized text in chat", async () => {
  for (const response of [{ action: "open_app" }, "a".repeat(4001), " "]) {
    assert.equal((await ask(async () => ({ response }))).status, 502);
  }
});

test("quota is distinguished when upstream supplies status", async () => {
  const result = await ask(async () => { throw { status: 429, message: "private" }; });
  assert.equal(result.status, 429);
  assert.deepEqual(await result.json(), { error: "quota_or_rate_limit" });
});
