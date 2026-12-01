# Agensi listing: onos-network-ops

Copy for the Agensi "Submit a Skill" form. Not part of the uploaded ZIP.

## Title
ONOS Network Ops

## Tagline
Diagnose and safely operate an ONOS SDN network from your AI agent.

## Price
Free

## Category
DevOps & Cloud

## Tags
onos, sdn, openflow, mininet, networking, mcp, flow-rules, network-troubleshooting

## Listing description

Turn your coding agent into an SDN operator for networks managed by the ONOS controller.

This skill teaches your agent how to use onos-mcp-server, an open-source MCP server that exposes the ONOS REST API as tools. Instead of guessing, the agent follows proven workflows:

- **Health check**: one call for the big picture, then drill-down into unreachable switches, inactive links, failed flows and faulty ports, summarized in a clear table.
- **"h1 can't ping h2"**: resolves both hosts, checks forwarding apps, computes the path, inspects each switch's flow table and port counters, then gives a root cause and a concrete fix.
- **Flow table audit**: finds shadowed rules, conflicting overlaps, rules stuck in PENDING_ADD and outputs to dead ports.
- **Safe changes**: adding or deleting flow rules and (de)activating ONOS apps always follows inspect, propose, confirm, apply, verify, with the flow ID returned for rollback.

Includes a flow-rule cheat sheet (match fields, actions, priorities, ready-made examples such as blocking SSH or a host pair) and a setup guide for Mininet labs.

### Requirements
- An ONOS controller (2.x or later) with its REST API reachable.
- onos-mcp-server running and connected to your agent (setup guide included). Works with any MCP-capable agent: Claude Code, Cursor, VS Code, Codex and others.

### Safety and network access
The skill contains only Markdown instructions: no scripts, no network calls of its own. The agent only talks to the onos-mcp-server instance you connect. Write operations require your explicit confirmation, and running the server with `MCP_READ_ONLY=true` removes them entirely.

## Compatibility note
Requires a running ONOS controller (2.x or later) and the onos-mcp-server MCP server connected to your agent. Works with any agent that supports MCP tools.

## Example session
Real session recorded on an ONOS + Mininet lab (10 switches, 20 hosts).

**User:** pc1 (10.0.40.1) can't reach db1 (10.0.30.1), why?

**Agent:**

**Root cause:** a manually installed DROP rule on db1's access switch. The network itself is healthy.

**What I checked**
- Topology: 10/10 switches up, 24 links ACTIVE, `org.onosproject.fwd` active.
- Hosts: pc1 is on `of:0000000000000311/2`, db1 on `of:0000000000000201/5`.
- Different subnets, so traffic crosses the router on `of:…0204` (gateways 10.0.40.254 and 10.0.30.254). ONOS finds 2 paths of 4 hops.
- Ports: only small, constant startup drops (2-4 per port), no errors.
- The rule that blocks it, on `of:0000000000000201`:

| Flow ID | App | Priority | Match | Action |
|---|---|---|---|---|
| 49539597483120076 | org.onosproject.rest | 40000 | ETH_TYPE=0x800, IP_PROTO=1, IPV4_DST=10.0.30.1/32 | DROP (7 packets matched) |

Its priority (40000) wins over the core rule (priority 5) that sends IPv4 packets to the controller, so `fwd` never sees the pings. It blocks ICMP to db1 from every host; TCP and UDP still get through.

**Fix (not applied):** `delete-flow deviceId=of:0000000000000201 flowId=49539597483120076`. Should I delete it? I'll then check that the rule is gone.

**User:** yes

**Agent:** Deleted. `of:0000000000000201` now only has the 4 default ONOS rules (LLDP, BDDP, ARP, IPv4 to controller), so pings to db1 reach ONOS again and `fwd` can install forwarding rules. Run `pc1 ping db1` in Mininet to confirm.

## Changelog
- **1.0.0**: first public release. Health check, connectivity diagnosis, flow audit and safe-change workflows; flow-rule reference; setup guide.

## Demo video (30-60 s)

Screen recording of an agent using the skill, as recommended on agensi.io/sell. Use it in the listing if the form allows, as a GIF in the README, and on social media with the listing link.

### Setup (off camera)
1. ONOS, the Mininet lab and onos-mcp-server running; skill installed in `~/.claude/skills/`.
2. Check the hosts: `pc1 ip -4 a`, `db1 ip -4 a` (10.0.40.1 and 10.0.30.1 in this lab) and that `pc1 ping -c1 db1` works.
3. Break the network with a manual rule on db1's edge switch:
   ```
   add-flow deviceId=of:0000000000000201
            match=["IPV4_DST=10.0.30.1", "IP_PROTO=ICMP"]
            actions=["DROP"]
   ```
4. Start the recording from a fresh Claude Code session, so the skill loads on camera.

### Storyboard
| Time | Screen |
|---|---|
| 0-5 s | Mininet: `pc1 ping -c2 db1` fails |
| 5-10 s | Claude Code: "pc1 (10.0.40.1) can't reach db1 (10.0.30.1), why?" |
| 10-35 s | Agent runs `list-hosts`, `find-paths`, `list-flows` and reports the DROP rule as root cause |
| 35-45 s | Agent proposes the exact `delete-flow` and waits; you type "yes" |
| 45-60 s | Agent deletes and verifies the rule; `pc1 ping -c2 db1` succeeds again |

Speed up the waiting parts when editing. Message to convey: diagnosis and fix in under a minute, with the user in control.

### Tools
GNOME screen recorder (Ctrl+Alt+Shift+R) or OBS Studio; `ffmpeg` to cut and to export a GIF for the README.
