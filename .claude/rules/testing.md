---
paths:
  - "src/test/**/*.java"
---

# Testing Rules

- Follow existing JUnit conventions.
- Use descriptive test method names.
- Test valid, invalid and edge-case inputs.
- Mock external dependencies when required.
- Never call the paid Anthropic API in unit tests.
- Avoid loading the Spring context unnecessarily.
- Preserve existing test coverage.