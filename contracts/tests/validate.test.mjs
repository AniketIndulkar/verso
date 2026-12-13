import assert from "node:assert/strict";
import { readFile, readdir } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { test } from "node:test";
import Ajv from "ajv";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const schemasDir = path.join(root, "schemas");
const fixturesDir = path.join(root, "fixtures");
const generatedDir = path.join(root, "src/generated");

const ajv = new Ajv({ allErrors: true, strict: false });

async function readJson(filePath) {
  return JSON.parse(await readFile(filePath, "utf8"));
}

async function loadSchemas() {
  const files = (await readdir(schemasDir)).filter((name) => name.endsWith(".json"));
  const schemas = {};
  for (const file of files) {
    const schema = await readJson(path.join(schemasDir, file));
    const id = file.replace(/\.json$/, "");
    schemas[id] = ajv.compile(schema);
  }
  return schemas;
}

const schemas = await loadSchemas();

const validCases = [
  ["questions", "questions.valid.json"],
  ["grade", "grade.valid.json"],
  ["grade", "grade.contradiction.json"],
  ["grade", "grade.contradiction.enforced.json"],
  ["grade", "grade.extra-points.json"],
  ["grade", "grade.extra-points.enforced.json"],
  ["grade", "grade.unverified-quote.json"],
  ["grade", "grade.unverified-quote.enforced.json"],
  ["call-card", "call-card.valid.json"],
  ["extracted-answers", "extracted-answers.valid.json"],
  ["extracted-answers", "extracted-answers.ungrounded.json"],
  ["capture", "capture.valid.json"],
];

const invalidCases = [
  ["questions", "questions.invalid.json"],
  ["grade", "grade.schema-invalid.json"],
];

for (const [schemaName, fixtureName] of validCases) {
  test(`${fixtureName} matches ${schemaName} schema`, async () => {
    const data = await readJson(path.join(fixturesDir, fixtureName));
    const validate = schemas[schemaName];
    const ok = validate(data);
    assert.equal(ok, true, ajv.errorsText(validate.errors));
  });
}

for (const [schemaName, fixtureName] of invalidCases) {
  test(`${fixtureName} is rejected by ${schemaName} schema`, async () => {
    const data = await readJson(path.join(fixturesDir, fixtureName));
    const validate = schemas[schemaName];
    assert.equal(validate(data), false);
  });
}

test("generated TypeScript files exist for every schema", async () => {
  const schemaFiles = (await readdir(schemasDir)).filter((name) => name.endsWith(".json"));
  for (const file of schemaFiles) {
    const tsName = file.replace(/\.json$/, ".ts");
    const tsPath = path.join(generatedDir, tsName);
    const contents = await readFile(tsPath, "utf8");
    assert.match(contents, /export (interface|type)/);
  }
});
