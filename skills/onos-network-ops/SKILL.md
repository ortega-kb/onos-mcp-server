---
name: onos-network-ops
description: Inspects, troubleshoots and safely changes an SDN network managed by the ONOS controller, through the onos-mcp-server MCP tools. Use when the user asks about ONOS, OpenFlow switches, SDN topology, hosts, flow rules, intents, port errors or drops, ONOS applications such as org.onosproject.fwd, or why two hosts cannot ping each other, including in Mininet labs.
license: MIT
---

# ONOS network operations

This skill drives [onos-mcp-server](https://github.com/ortega-kb/onos-mcp-server), an MCP server that exposes the ONOS REST API as tools. It tells you which tool to call for each kind of request, in what order, how to report the result, and how to change the network safely.

## Scope

- In scope: reading and diagnosing the network ONOS controls, and the four write tools (`add-flow`, `delete-flow`, `activate-application`, `deactivate-application`).
- Out of scope: configuring ONOS itself (Karaf CLI, cluster, netcfg), driving Mininet, calling the ONOS REST API directly. For those, explain what the user should run; do not improvise with shell commands.

## Safety and data access

- This skill contains no code and makes no network call of its own. It only uses the tools of the onos-mcp-server instance the user has connected.
- The write tools act on a live network. Never call them without the user's explicit yes to the exact call (see *Changing the network*).
- Never print ONOS or MCP credentials, even if the user pastes them.

## Before anything else

1. Check that the ONOS tools are available (`network-summary`, `list-devices`, `list-flows`...). Depending on the client they may be prefixed, e.g. `mcp__onos__network-summary`.
2. If they are missing, the server is not connected: follow `references/setup.md` and stop there.
3. If the four write tools are missing, the server runs with `MCP_READ_ONLY=true`. Say so when the user asks for a change; do not look for a workaround.

## Identifiers

| Object | Format | Example |
|---|---|---|
| Device | `of:` + 16 hex digits | `of:0000000000000001` |
| Host | `MAC/VLAN` or bare MAC | `00:00:00:00:00:01/None` |
| Port on a device | `deviceId/port` | `of:0000000000000001/2` |
| Application | reverse-DNS name | `org.onosproject.fwd` |

Never invent an ID. Get it from `network-summary`, `list-devices` or `list-hosts`. If the user names a host by IP, resolve it with `list-hosts ip=...`. Mininet names (`h1`, `s1`, `spine1`) are not ONOS IDs. Resolve hosts by IP. For switches, `get-device` shows the Mininet name in the `datapathDescription` annotation and in port names (`spine1-eth1`); `list-devices` does not. Built-in Mininet topologies map `s1` to `of:0000000000000001`, custom ones often set their own DPIDs.

## Picking the tool

| The user wants... | Call |
|---|---|
| A general picture / "is the network OK?" | `network-summary` first, always |
| Switches and their state | `list-devices` (`available=false` for unreachable ones), then `get-device` |
| End hosts, who is where | `list-hosts` (filter by `deviceId`, `ip` or `mac`), `get-host` |
| How devices are wired | `list-links` (optionally `deviceId`) |
| The route between two endpoints | `find-paths src=... dst=...` (devices or hosts) |
| Errors, drops, a faulty port | `get-port-statistics onlyProblems=true` (optionally `deviceId`) |
| What a switch does with traffic | `list-flows deviceId=...` (also `appId`, `state`) |
| Intent-based connectivity | `list-intents` (`state=FAILED` to find problems) |
| Which ONOS apps run | `list-applications state=ACTIVE` or `nameContains=...`, then `get-application` |

List tools return `{total, offset, limit, hasMore, items}`. Prefer filters over paging; only page with `offset` when `hasMore` is true and the user needs the rest.

Clients that support MCP resources can also read `onos://topology`, `onos://devices`, `onos://devices/{deviceId}` and `onos://applications/active`.

## Workflows

### Network health check
1. `network-summary`: note unreachable devices, links that are not ACTIVE, flows not in ADDED state, active apps.
2. Drill into anything abnormal: `list-devices available=false`, `get-port-statistics onlyProblems=true`, `list-flows state=FAILED` or `state=PENDING_ADD`.
3. Report with the *Health report* format below.

### Two hosts cannot communicate
The server also ships this as the `diagnose-host-connectivity` prompt.
1. `network-summary`: is a forwarding app (`org.onosproject.fwd`) or are intents active? Without either, ONOS forwards nothing by itself.
2. `get-host` for both hosts. If ONOS does not know a host, it has sent no traffic yet (in Mininet, run `pingall` once) or it sits behind a down port.
3. `find-paths src=<host1> dst=<host2>`: no path means a topology problem (link down, device unreachable, separate clusters). If the hosts are in different IP subnets, `fwd` only switches at layer 2: traffic goes through a gateway (often a router host such as `x.x.x.254`). Check it with `list-hosts ip=<gateway>` and diagnose each leg (source to gateway, gateway to destination).
4. `list-flows deviceId=...` for each device on the path: look for a forwarding rule, a higher-priority `DROP`, or rules stuck in `PENDING_ADD` / `FAILED`.
5. `get-port-statistics onlyProblems=true deviceId=...` on those devices.
6. Report with the *Diagnosis* format below. Do not apply the fix without asking.

### Flow table audit
Also available as the `audit-device-flows` prompt. `get-device`, then `list-flows deviceId=...` (page through all of them), and report: flows not ADDED, rules shadowed by a broader higher-priority rule, conflicting overlaps, output to disabled or missing ports, and which app owns what.

### Changing the network
1. Inspect first (current flows, apps, path).
2. Show the exact call you plan to make (device, match, actions, priority) and its effect.
3. Wait for an explicit yes, then call it.
4. Verify: `list-flows deviceId=...` should show the new rule as ADDED; re-run the relevant check.
5. Give the user the flow ID so the change can be undone with `delete-flow deviceId=... flowId=...`.

Flow syntax, priorities and ready-made examples (block a host, forward a port, temporary rules): `references/flow-rules.md`.

## Report formats

### Health report
```
| Area        | Status | Details                          |
|-------------|--------|----------------------------------|
| Devices     | OK/KO  | 3/3 available                    |
| Links       | OK/KO  | 4 ACTIVE                         |
| Flows       | OK/KO  | 2 PENDING_ADD on of:...0002      |
| Ports       | OK/KO  | of:...0001/3: 1 204 rx drops     |
| Apps        | info   | fwd, openflow, lldpprovider      |
```
Then one line per problem: likely cause and suggested next step.

### Diagnosis
- **Symptom**: what the user reported.
- **Evidence**: the tool results that matter, with IDs.
- **Root cause**: the most likely one, and how sure you are.
- **Fix**: the exact tool call or user action, not yet applied.

## Pitfalls

- **Deactivating `org.onosproject.fwd`** removes the reactive flows it installed: traffic stops immediately in most labs. Warn before doing it.
- **Hosts appear only after they send traffic.** An empty host list in a fresh Mininet lab is normal.
- **Reactive flows expire.** `fwd` rules have short idle timeouts; a missing flow is not necessarily a bug, and `list-flows appId=org.onosproject.fwd` is often empty on an idle network.
- **ONOS installs default rules on every switch** (app `org.onosproject.core`, all `-> OUTPUT=CONTROLLER`): LLDP `ETH_TYPE=0x88cc`, BDDP `0x8942` and ARP `0x806` at priority 40000, IPv4 `0x800` at priority 5. They are normal: do not report them as conflicts or shadowing.
- **Priority decides.** A rule only takes effect if no higher-priority rule matches first; `fwd` uses low priorities (around 10), `add-flow` defaults to 40000. That ties with the core ARP/LLDP rules: use a higher priority for a rule that must win over them.
- **Small, constant drop counters** (a few `rxDropped` on every port since the switch connected) are startup noise. Flag a port only when drops or errors are significant compared to its packet count, or keep growing.
- **The `local` port** of an Open vSwitch is normally disabled; it is not a fault.
- **`PENDING_ADD` that never clears** usually means the switch rejected the rule or lost its controller connection: check `get-device` availability.
- **Large networks:** always filter `list-flows` by `deviceId` or `appId`; an unfiltered call can be very long.
