import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

function load(name) {
  return JSON.parse(
    readFileSync(new URL(`../content/${name}.json`, import.meta.url), "utf8"),
  );
}

function shape(value) {
  if (Array.isArray(value)) return value.map(shape);
  if (value && typeof value === "object") {
    return Object.fromEntries(
      Object.keys(value)
        .sort()
        .map((key) => [key, shape(value[key])]),
    );
  }
  if (typeof value !== "string" || value.trim() === "") {
    throw new Error("empty or non-string copy");
  }
  return "string";
}

test("az, en and ru share the same copy shape", () => {
  const az = shape(load("az"));
  assert.deepEqual(shape(load("en")), az);
  assert.deepEqual(shape(load("ru")), az);
});
