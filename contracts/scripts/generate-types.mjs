import { mkdir, readdir, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { compileFromFile } from "json-schema-to-typescript";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const schemasDir = path.join(root, "schemas");
const outDir = path.join(root, "src/generated");

await mkdir(outDir, { recursive: true });

const schemaFiles = (await readdir(schemasDir))
  .filter((name) => name.endsWith(".json"))
  .sort();

const exports = [];
for (const file of schemaFiles) {
  const schemaPath = path.join(schemasDir, file);
  const ts = await compileFromFile(schemaPath, {
    cwd: schemasDir,
    bannerComment:
      "/* eslint-disable */\n/** Generated from JSON Schema. Do not edit. */",
  });
  const base = file.replace(/\.json$/, "");
  await writeFile(path.join(outDir, `${base}.ts`), ts);
  exports.push(`export * from "./${base}.js";`);
}

await writeFile(`${outDir}/index.ts`, `${exports.join("\n")}\n`);
console.log(`Wrote ${schemaFiles.length} TypeScript contract files to ${outDir}`);
