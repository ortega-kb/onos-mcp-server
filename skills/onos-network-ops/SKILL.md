---
name: onos-network-ops
description: Inspect, troubleshoot and operate an SDN network managed by the ONOS controller through onos-mcp-server. Use when the user asks about ONOS, OpenFlow switches, network topology, hosts, flow rules, port errors, intents, ONOS applications, or why two hosts cannot reach each other (including Mininet labs).
---

# ONOS network operations

This skill drives [onos-mcp-server](https://github.com/ortega-kb/onos-mcp-server), an MCP server that exposes the ONOS REST API as tools. It tells you which tool to call for each kind of request, in what order, and how to change the network safely.

## Before anything else

1. Check that the ONOS tools are available (`network-summary`, `list-devices`, `list-flows`...). Depending on the client they may be prefixed, e.g. `mcp__onos__network-summary`.
2. If they are missing, the server is not connected: follow `references/setup.md` and stop there.
3. If `add-flow`, `delete-flow`, `activate-application` and `deactivate-application` are missing, the server runs with `MCP_READ_ONLY=true`. Say so when the user asks for a change; do not look for a workaround.

## Identifiers

| Object | Format | Example |
|---|---|---|
| Device | `of:` + 16 hex digits | `of:0000000000000001` |
| Host | `MAC/VLAN` or bare MAC | `00:00:00:00:00:01/None` |
| Port on a device | `deviceId/port` | `of:0000000000000001/2` |
| Application | reverse-DNS name | `org.onosproject.fwd` |

Never invent an ID. Get it from `network-summary`, `list-devices` or `list-hosts`. If the user names a host by IP, resolve it with `list-hosts ip=...`.

## Picking the tool

| The user wants... | Call |
|---|---|
| A general picture / "is the network OK?" | `network-summary` first, always |
| Switches and their state | `list-devices` (`available=false` for unreachable ones), then `get-device` |
| End hosts, who is where | `list-hosts` (filter by `deviceId`, `ip` or `mac`), `get-host` |
| How devices are wired | `list-links` (optionally `deviceId`) |
| The route between two endpoints | `find-paths src=... dst=...` (devices or hosts) |
| Errors, drops, a faulty port | `get-port-statistics onlyProblems=true` |
| What a switch does with traffic | `list-flows deviceId=...` |
| Intent-based connectivity | `list-intents` (filter `state=FAILED` to find problems) |
| Which ONOS apps run | `list-applications state=ACTIVE`, `get-application` |

List tools return `{total, offset, limit, hasMore, items}`. Prefer filters (`deviceId`, `appId`, `state`) over paging; only page with `offset` when `hasMore` is true and the user needs the rest.

## Workflows

### Network health check
1. `network-summary`: note unreachable devices, links that are not ACTIVE, flows not in ADDED state, active apps.
2. Drill into anything abnormal: `list-devices available=false`, `get-port-statistics onlyProblems=true`, `list-flows state=FAILED` or `PENDING_ADD`.
3. Report in a short table: what is healthy, what is not, likely cause.

### Two hosts cannot communicate
The server also ships this as the `diagnose-host-connectivity` prompt. Steps:
1. `network-summary`: is a forwarding app (`org.onosproject.fwd`) or are intents active? Without either, ONOS forwards nothing by itself.
2. `get-host` for both hosts. If ONOS does not know a host, it has sent no traffic yet (in Mininet, run `pingall` once) or it sits behind a down port.
3. `find-paths src=<host1> dst=<host2>`: no path means a topology problem (link down, device unreachable, separate clusters).
4. `list-flows deviceId=...` for each device on the path: look for a forwarding rule, a higher-priority `DROP`, or rules stuck in `PENDING_ADD` / `FAILED`.
5. `get-port-statistics onlyProblems=true` on those devices.
6. Give the most likely root cause and a concrete fix. Do not apply it without asking.

### Flow table audit
Also available as the `audit-device-flows` prompt. `get-device` then `list-flows deviceId=...` (page through all of them), and report: flows not ADDED, rules shadowed by a broader higher-priority rule, conflicting overlaps, output to disabled or missing ports, and which app owns what.

### Changing the network
`add-flow`, `delete-flow`, `activate-application` and `deactivate-application` act on a live network.
1. Inspect first (current flows, apps, path).
2. Show the exact call you plan to make (device, match, actions, priority) and its effect.
3. Wait for an explicit yes, then call it.
4. Verify: `list-flows deviceId=...` should show the new rule as ADDED; re-run the relevant check.
5. Give the user the flow ID so the change can be undone with `delete-flow`.

Flow syntax, priorities and ready-made examples (block a host, forward a port, temporary rules): `references/flow-rules.md`.

## Pitfalls

- **Deactivating `org.onosproject.fwd`** removes the reactive flows it installed: traffic stops immediately in most labs. Warn before doing it.
- **Hosts appear only after they send traffic.** An empty host list in a fresh Mininet lab is normal.
- **Reactive flows expire.** `fwd` rules have short idle timeouts; a missing flow is not necessarily a bug.
- **Priority decides.** A rule only takes effect if no higher-priority rule matches first; `fwd` uses low priorities (around 10), `add-flow` defaults to 40000.
- **`PENDING_ADD` that never clears** usually means the switch rejected the rule or lost its controller connection: check `get-device` availability.
- **Large networks:** always filter `list-flows` by `deviceId` or `appId`; an unfiltered call can be very long.
