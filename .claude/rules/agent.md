---
paths:
  - "src/main/java/**/service/AgentService.java"
  - "src/main/java/**/tool/**/*.java"
---

# Agent Implementation Rules

- Preserve complete assistant content blocks.
- Process tool calls using the tool-use loop.
- Match tool results with their tool-use IDs.
- Preserve sequential and parallel execution behaviour.
- Maintain existing maximum API-call limits.
- Use toolUse._input() for tool arguments.
- Do not use the incompatible toolUse.input() method.
- Preserve session memory behaviour.