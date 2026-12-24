import json
import os
import sys
from pathlib import Path

data = json.load(sys.stdin)

event = data["hook_event_name"]
file_path = data.get("tool_input", {}).get("file_path")

if not file_path:
    sys.exit(0)

project = Path(os.environ["CLAUDE_PROJECT_DIR"])
target = (Path(data["cwd"]) / file_path).resolve()
lab = (project / "permission-lab").resolve()

if event == "PreToolUse":
    if target == lab / "hook-protected.txt":
        print("Blocked by PreToolUse hook", file=sys.stderr)
        sys.exit(2)

if event == "PostToolUse":
    if target == lab / "routine.txt":
        with open(lab / "hook-audit.log", "a") as log:
            log.write(f"File modified: {target.name}\n")

sys.exit(0)