#!/usr/bin/env node
// Fails if any given spec file contains a focused test (`describe.only`,
// `it.only`, `test.only`), which would silently skip the rest of the suite.
// Run by lint-staged on staged *.spec.ts files.
import { readFileSync } from "node:fs";

const FOCUSED = /\b(describe|it|test)\.only\s*\(/;

let found = false;
for (const file of process.argv.slice(2)) {
  readFileSync(file, "utf8")
    .split("\n")
    .forEach((line, idx) => {
      if (FOCUSED.test(line)) {
        console.error(`${file}:${idx + 1}: ${line.trim()}`);
        found = true;
      }
    });
}

if (found) {
  console.error("Remove the .only calls above before committing.");
  process.exit(1);
}
