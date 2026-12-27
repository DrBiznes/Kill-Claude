@AGENTS.md

# Only for Claude

Everything about the project is in [AGENTS.md](AGENTS.md), loaded by the line above. Write project rules there. This page holds only what no other agent can use.

- **Blockbench** runs with the GeckoLib plugin and the Blockbench MCP (`.mcp.json`, `localhost:3000/bb-mcp`). It must be open for the `mcp__blockbench__*` tools to connect. Load the `blockbench-use` skill before driving it.
- **Cloud sessions:** [docs/dev/CLOUD.md](docs/dev/CLOUD.md).
- **Work handed to agents that aren't Claude,** and their requests: [docs/dev/OTHER_AGENTS.md](docs/dev/OTHER_AGENTS.md).

**Known environment issue (Claude sessions on the user's Windows machine):** Gradle fails immediately with
`java.io.IOException: Unable to establish loopback connection` because the JDK can't create its
internal AF_UNIX socket in the session temp dir. Fix by pointing it at a project-local dir:

```powershell
$env:JAVA_TOOL_OPTIONS='-Djdk.net.unixdomain.tmpdir=C:\hackerman\Kill-Claude\.gradle\udtmp'
```

(`.gradle/` is gitignored; create `udtmp` inside it if missing.)
