import assert from "node:assert/strict";
import { webcrypto } from "node:crypto";
import vm from "node:vm";

const base = process.argv[2] || "http://localhost:8080";
async function get(path) {
  const response = await fetch(new URL(path, base));
  assert.equal(response.status, 200, path);
  return response;
}

assert.equal((await (await get("/actuator/health")).json()).status, "UP");
assert.match(await (await get("/")).text(), /Borrow and return demo/);
await get("/catalog.css");
const script = await (await get("/catalog.js")).text();

const ids = ["start", "borrow", "conflict", "return", "status", "output"];
const elements = Object.fromEntries(ids.map((id, i) => [id, {
  textContent: "", disabled: i > 0 && i < 4,
  addEventListener(type, action) { if (type === "click") this.click = action; }
}]));
vm.runInNewContext(script, {
  document: {
    querySelector: selector => elements[selector.slice(1)],
    getElementById: id => elements[id]
  },
  crypto: webcrypto,
  fetch: (path, options) => fetch(new URL(path, base), options)
});

const expected = [/one copy and two sample readers/, /returned HTTP 201/, /returned HTTP 409/, /Copies available: 1/];
for (const [i, id] of ids.slice(0, 4).entries()) {
  assert.equal(elements[id].disabled, false, id);
  await elements[id].click();
  assert.match(elements.status.textContent, expected[i]);
  console.log(elements.status.textContent);
}
assert.equal(elements.start.disabled, false);
assert.match(elements.output.textContent, /POST \/api\/v1\/loans → 409/);
const invalid = await fetch(new URL("/api/v1/books", base), {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({title:""})
});
assert.equal(invalid.status, 400);
assert.match(invalid.headers.get("content-type"), /application\/problem\+json/);
assert.ok((await invalid.json()).errors.title);
console.log("Health, homepage, assets, four live API demo steps, and validation: PASS");
