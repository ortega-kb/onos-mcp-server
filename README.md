# ONOS MCP Server

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen)](https://spring.io/projects/spring-boot)
[![Java 25](https://img.shields.io/badge/Java-25-blue)](https://openjdk.org/projects/jdk/25/)
[![MCP](https://img.shields.io/badge/MCP-Model%20Context%20Protocol-orange)](https://modelcontextprotocol.io/)

**ONOS MCP Server** is a bridge between the **Model Context Protocol (MCP)** and the **Open Network Operating System (ONOS)**. It lets AI models inspect and operate your SDN (Software-Defined Networking) infrastructure: inventory, topology, flow rules and applications.

---

## Features

- **Network overview**: one call (`network-summary`) returns devices, hosts, links, clusters, flow states and active applications.
- **Compact, filterable responses**: list tools return small summaries with filters and paging (`total`, `hasMore`), so large networks fit in the model's context.
- **Readable flow rules**: selectors and treatments are rendered as `TYPE=value` lists (`IN_PORT=1, IPV4_DST=10.0.0.2/32` -> `OUTPUT=2`), and `add-flow` accepts the same syntax.
- **Topology**: links, shortest paths between devices or hosts, per-port statistics and intents.
- **Safe operations**: MCP behaviour hints (read-only / destructive), a read-only mode, API key protection and Origin validation.
- **MCP resources, prompts and completions**: topology/device snapshots, guided diagnostics, and auto-completion of device and host IDs.
- **Resilient ONOS client**: pooled HTTP connections, timeouts, bounded retries for reads, short-lived caches and parallel calls on virtual threads.

---

## Prerequisites

- **Java 25** (a full JDK, with `javac`).
- **Maven 3.9+** (or use the included `./mvnw`).
- A running **ONOS Controller** (v2.x or higher recommended) with its REST API reachable.

---

## Configuration

All settings can be overridden with environment variables.

| Variable | Description | Default |
|----------|-------------|---------|
| `ONOS_CONTROLLER_HOST` | URL of the ONOS controller | `http://localhost:8181` |
| `ONOS_CONTROLLER_USERNAME` | ONOS user with REST access | `onos` |
| `ONOS_CONTROLLER_PASSWORD` | ONOS password | `rocks` |
| `ONOS_CONNECT_TIMEOUT_MS` | Connection timeout to ONOS | `2000` |
| `ONOS_READ_TIMEOUT_MS` | Read timeout for ONOS responses | `10000` |
| `SERVER_ADDRESS` | Interface the MCP server listens on | `127.0.0.1` |
| `SERVER_PORT` | Port of the MCP server | `8080` |
| `MCP_API_KEY` | When set, clients must send `Authorization: Bearer <key>` or `X-API-Key: <key>` | _(none)_ |
| `MCP_ALLOWED_ORIGINS` | Comma-separated browser origins allowed to call `/mcp` (only loopback origins when empty) | _(none)_ |
| `MCP_READ_ONLY` | `true` removes the tools that change the network | `false` |
| `ONOS_HTTP_LOG_LEVEL` | `DEBUG` logs every request sent to ONOS | `INFO` |

> [!IMPORTANT]
> The server listens on `127.0.0.1` by default. If you expose it on another interface (`SERVER_ADDRESS=0.0.0.0`), set `MCP_API_KEY`: the endpoint can change flow rules and applications.

---

## Getting Started

### 1. Build the project
```bash
./mvnw clean package
```

### 2. Run the server
```bash
java -jar target/onos-mcp-server-0.0.1-SNAPSHOT.jar
# or
./mvnw spring-boot:run
```

The MCP endpoint (Streamable HTTP) is then available at `http://localhost:8080/mcp`.

---

## Connecting MCP Clients

The server uses the **Streamable HTTP** transport: start it first, then point your client at its URL.

**Claude Code**
```bash
claude mcp add --transport http onos http://localhost:8080/mcp
# with an API key
claude mcp add --transport http onos http://localhost:8080/mcp --header "Authorization: Bearer <key>"
```

**JSON configuration** (Claude Code `.mcp.json`, Cursor, VS Code and other clients supporting HTTP servers)
```json
{
  "mcpServers": {
    "onos": {
      "type": "http",
      "url": "http://localhost:8080/mcp",
      "headers": { "Authorization": "Bearer <key>" }
    }
  }
}
```

**Clients that only support STDIO** (e.g. Claude Desktop) can use the [`mcp-remote`](https://www.npmjs.com/package/mcp-remote) bridge:
```json
{
  "mcpServers": {
    "onos": {
      "command": "npx",
      "args": ["mcp-remote", "http://localhost:8080/mcp"]
    }
  }
}
```

**Debugging**: `npx @modelcontextprotocol/inspector`, then connect to `http://localhost:8080/mcp`.

---

## Available MCP Tools

List tools return `{ total, offset, limit, hasMore, items }` and accept `offset` / `limit`.

### Overview and topology
- `network-summary`: devices (and unreachable ones), hosts, links by state, clusters, flows by state, active applications.
- `list-links`: infrastructure links, optionally for one device.
- `find-paths`: shortest paths between two devices or hosts (hosts are resolved to their edge device).
- `get-port-statistics`: per-port counters; `onlyProblems=true` keeps ports with drops or errors.
- `list-intents`: intents, filterable by application and state.

### Devices and hosts
- `list-devices`: compact device list, filterable by availability.
- `get-device`: one device with all its ports and its flow count per state.
- `list-hosts`: end hosts, filterable by device, IP or MAC.
- `get-host`: one host by `MAC/VLAN` or bare MAC.

### Flows
- `list-flows`: flow rules, filterable by device, application and state.
- `add-flow`*: install a flow, e.g. `match: ["IN_PORT=1", "IPV4_DST=10.0.0.2"]`, `actions: ["OUTPUT=2"]`. Prerequisites such as `ETH_TYPE=0x0800` are added automatically. Returns the new flow ID.
- `delete-flow`*: remove a flow by device and flow ID.

### Applications
- `list-applications`: installed applications, filterable by state and name.
- `get-application`: one application (its readme only on request).
- `activate-application`*: activate an application and return its new state.
- `deactivate-application`*: deactivate an application and return its new state.

\* Not registered when `MCP_READ_ONLY=true`.

### Resources
- `onos://topology`: network summary plus every link.
- `onos://devices`: compact list of all devices.
- `onos://devices/{deviceId}`: one device with ports and flow counts (device IDs auto-complete).
- `onos://applications/active`: active applications.

### Prompts
- `diagnose-host-connectivity` (`srcHost`, `dstHost`): guided investigation of why two hosts cannot communicate.
- `audit-device-flows` (`deviceId`): review a device's flow table for conflicts, shadowed rules and failures.

---

## Agent Skill

[`skills/onos-network-ops`](skills/onos-network-ops) is an Agent Skill that teaches an agent how to use this server: which tool to call first, troubleshooting workflows, report formats and a safe procedure for changing flows and applications.

![Claude Code with the onos-network-ops skill finds a DROP rule blocking pings, deletes it after confirmation, and ping works again](docs/assets/onos-network-ops-demo.gif)

Install it for Claude Code (all projects, or only the current one):

```bash
cp -r skills/onos-network-ops ~/.claude/skills/
# or
cp -r skills/onos-network-ops .claude/skills/
```

Build the ZIP for a marketplace upload with `scripts/package-skill.sh` (output in `dist/`). Test prompts are in [`skills/evals`](skills/evals).

---

## Project Structure

```
com.ortegakb.onos_mcp_server
├── config/        properties, cache, HTTP client and MCP access filter
├── onos/          ONOS REST access: Feign clients, DTOs, error decoder, retrying client
├── application/   application service and tools
├── device/        device service and tools
├── host/          host service and tools
├── flow/          flow service, tools, rule parser and formatter
├── topology/      summary, links, paths, statistics and intents
├── mcp/           MCP resources, prompts and completions
└── support/       shared helpers: paging, ID validation, errors, parallel calls
```

---

## Tests

```bash
./mvnw test
```

The tests run against a WireMock stub of the ONOS REST API, including an end-to-end test that uses a real MCP client over Streamable HTTP. No ONOS instance is needed.

---

## Tech Stack

- **Core**: Java 25, Spring Boot 4.2
- **AI/MCP**: Spring AI 2.0 MCP Server (Streamable HTTP, annotation-based tools, resources, prompts and completions)
- **REST client**: Spring Cloud OpenFeign with Apache HttpClient 5
- **Caching**: Caffeine
- **Testing**: JUnit 5, AssertJ, WireMock

---

Created by [ortega-kb](https://github.com/ortega-kb)
