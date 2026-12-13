# Contracts

JSON Schemas and shared fixtures for questions, grades, call cards, extracted answers, and captures.

- Schemas live in `schemas/`
- Fixtures live in `fixtures/` and are used by both TypeScript tests here and Kotlin `commonTest` in `/shared`
- `npm test` regenerates TypeScript types in `src/generated/` and validates fixtures

Kotlin domain types are written by hand and checked against these same fixtures. The TypeScript types are generated from the schemas.
