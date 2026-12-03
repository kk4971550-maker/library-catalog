"use strict";

const statusLine = document.querySelector("#status");
const output = document.querySelector("#output");
const buttons = ["start", "borrow", "conflict", "return"].map(id => document.getElementById(id));
let stage = 0;
let busy = false;
let sample = {};
let responses = [];

function render() {
  buttons.forEach((button, index) => { button.disabled = busy || index !== stage; });
}

async function call(method, path, body, expected) {
  const options = { method, cache: "no-store" };
  if (body !== undefined) {
    options.headers = { "Content-Type": "application/json" };
    options.body = JSON.stringify(body);
  }
  const response = await fetch(path, options);
  const raw = await response.text();
  let data;
  try { data = JSON.parse(raw); } catch { data = raw; }
  responses.push(method + " " + path + " → " + response.status + "\n" + JSON.stringify(data, null, 2));
  output.textContent = responses.join("\n\n");
  output.scrollTop = output.scrollHeight;
  if (response.status !== expected) {
    throw new Error(typeof data?.detail === "string" ? data.detail : "Unexpected HTTP status " + response.status + ".");
  }
  return data;
}

function isbnFor(suffix) {
  const digits = "978" + suffix;
  const sum = [...digits].reduce((total, digit, i) => total + Number(digit) * (i % 2 === 0 ? 1 : 3), 0);
  return digits + String((10 - sum % 10) % 10);
}

const steps = [
  async () => {
    responses = [];
    sample = {};
    const random = new Uint32Array(1);
    crypto.getRandomValues(random);
    const suffix = String(random[0] % 1000000000).padStart(9, "0");
    sample.book = await call("POST", "/api/v1/books", {
      title: "Demo Book " + suffix, author: "Sample Author", isbn: isbnFor(suffix),
      publicationYear: 2024, copiesAvailable: 1
    }, 201);
    sample.first = await call("POST", "/api/v1/members",
      { name: "Sample Reader One", email: "reader-one-" + suffix + "@example.com", tier: "BASIC" }, 201);
    sample.second = await call("POST", "/api/v1/members",
      { name: "Sample Reader Two", email: "reader-two-" + suffix + "@example.com", tier: "BASIC" }, 201);
    return "Ready: one copy and two sample readers.";
  },
  async () => {
    sample.loan = await call("POST", "/api/v1/loans", { bookId: sample.book.id, memberId: sample.first.id }, 201);
    return "Reader one borrowed the only copy. The API returned HTTP 201.";
  },
  async () => {
    await call("POST", "/api/v1/loans", { bookId: sample.book.id, memberId: sample.second.id }, 409);
    return "Reader two was turned away: no copies were available. The API returned HTTP 409.";
  },
  async () => {
    await call("POST", "/api/v1/loans/" + sample.loan.id + "/return", undefined, 200);
    const book = await call("GET", "/api/v1/books/" + sample.book.id, undefined, 200);
    return "Book returned. Copies available: " + book.copiesAvailable + ".";
  }
];

buttons.forEach((button, index) => button.addEventListener("click", async () => {
  if (busy || stage !== index) return;
  busy = true;
  statusLine.textContent = "Calling the API…";
  render();
  try {
    statusLine.textContent = await steps[index]();
    stage = (index + 1) % steps.length;
  } catch (error) {
    statusLine.textContent = "Could not finish this run. " + error.message + " Start again with new sample records.";
    stage = 0;
  } finally {
    busy = false;
    render();
  }
}));
