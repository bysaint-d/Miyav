import assert from "node:assert/strict";
import test from "node:test";
import { advance, exampleSchedule, quote, validateMating } from "../lib/marketplace.ts";

test("30 AZN at 1000 basis points splits 3 and 27", () => {
  const result = quote(30, exampleSchedule(1000));
  assert.equal(result.platformAmount, 3);
  assert.equal(result.providerAmount, 27);
  assert.equal(result.source, "global");
});

test("promotion beats the global rate and a fixed fee is added", () => {
  const result = quote(30, [
    ...exampleSchedule(1000),
    { source: "promotion", category: "walking", rateBps: 0, fixedFee: 1, active: true },
  ], "walking");
  assert.equal(result.source, "promotion");
  assert.equal(result.platformAmount, 1);
  assert.equal(result.providerAmount, 29);
});

test("paid cannot be reached from pending", () => {
  assert.throws(() => advance("pending", "paid"), /INVALID_TRANSITION/);
  assert.equal(advance("pending", "accepted"), "accepted");
});

test("mating draft needs a photo and a real description", () => {
  const draft = {
    name: "Boncuk",
    breed: "Labrador",
    ageMonths: 24,
    weightKg: 18,
    description: "Looking for a suitable partner nearby.",
    healthNotes: "owner notes",
    photoName: "",
  };
  assert.equal(validateMating(draft), false);
  assert.equal(validateMating({ ...draft, photoName: "boncuk.jpg" }), true);
});
