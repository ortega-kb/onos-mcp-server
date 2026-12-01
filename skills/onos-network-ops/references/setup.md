# Setting up onos-mcp-server

Use this only when the ONOS tools are not available in the agent.

## Requirements

- A running ONOS controller (2.x or later) with its REST API reachable, by default `http://localhost:8181`.
- Java 25 (full JDK) and Maven 3.9+ (or the bundled `./mvnw`).

## Build and run

```bash
git clone https://github.com/ortega-kb/onos-mcp-server
cd onos-mcp-server
./mvnw clean package
java -jar target/onos-mcp-server-0.0.1-SNAPSHOT.jar
```

The MCP endpoint (Streamable HTTP) is then `http://localhost:8080/mcp`.

## Main settings (environment variables)

| Variable | Default | Purpose |
|---|---|---|
| `ONOS_CONTROLLER_HOST` | `http://localhost:8181` | ONOS URL |
| `ONOS_CONTROLLER_USERNAME` / `ONOS_CONTROLLER_PASSWORD` | ONOS factory defaults (`onos` / `rocks`) | ONOS REST credentials; change them outside a lab |
| `SERVER_ADDRESS` / `SERVER_PORT` | `127.0.0.1` / `8080` | where the MCP server listens |
| `MCP_API_KEY` | none | require `Authorization: Bearer <key>` |
| `MCP_READ_ONLY` | `false` | `true` removes every tool that changes the network |

If the server listens on anything other than localhost, set `MCP_API_KEY`: the endpoint can change flows and applications. For a first try on a production network, start with `MCP_READ_ONLY=true`.

## Connect the agent

Claude Code:
```bash
claude mcp add --transport http onos http://localhost:8080/mcp
```

JSON config (Cursor, VS Code, `.mcp.json`...):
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

STDIO-only clients can use `npx mcp-remote http://localhost:8080/mcp`.

## Quick lab with Mininet

```bash
sudo mn --topo tree,2 --controller remote,ip=<onos-ip>,port=6653 --switch ovsk,protocols=OpenFlow13
mininet> pingall
```

Activate forwarding in ONOS first (`org.onosproject.fwd`, plus `org.onosproject.openflow`), otherwise `pingall` fails and no host is discovered.

## Network access

The skill itself makes no network call. The setup it describes involves:

- the MCP client talking to onos-mcp-server (`http://localhost:8080/mcp` by default);
- onos-mcp-server talking to the ONOS REST API (`http://localhost:8181` by default);
- one-time downloads: `git clone` from GitHub, Maven dependencies, and `npx mcp-remote` from npm if used;
- Mininet switches connecting to ONOS over OpenFlow (port 6653).

Everything else stays between the user's own machines.

## Troubleshooting the connection

- Tools missing: the server is not running or the client points to the wrong URL.
- Errors on every call: wrong ONOS URL or credentials; check `ONOS_CONTROLLER_HOST` and that `http://<onos>:8181/onos/v1/devices` answers.
- 401 from the MCP server: the client does not send the API key.
