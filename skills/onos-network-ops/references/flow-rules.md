# Flow rules with onos-mcp-server

`list-flows` shows rules as `selector -> treatment`, e.g. `ETH_TYPE=0x800, IPV4_DST=10.0.0.2/32 -> OUTPUT=2`. `add-flow` takes the same `TYPE=value` syntax.

## add-flow parameters

| Parameter | Required | Notes |
|---|---|---|
| `deviceId` | yes | e.g. `of:0000000000000001` |
| `match` | yes | list of criteria; a match-all rule is refused |
| `actions` | yes | list of actions; `DROP` must be alone |
| `priority` | no | 0-65535, default 40000, higher wins |
| `permanent` | no | default true |
| `timeoutSec` | no | idle timeout, required when `permanent=false` |
| `appId` | no | owning app, default is the ONOS REST app |

Returns the new flow ID, to keep for `delete-flow deviceId=... flowId=...`. The rule starts as `PENDING_ADD` and is normally `ADDED` within a few seconds.

Rules added this way belong to `org.onosproject.rest` unless `appId` is set: `list-flows appId=org.onosproject.rest` lists every manual rule, which is the quickest way to find a forgotten DROP.

## Match criteria

`IN_PORT`, `ETH_TYPE` (`0x0800`, `IPV4`, `ARP`, `IPV6`, `LLDP`), `ETH_SRC`, `ETH_DST`, `VLAN_VID`, `VLAN_PCP`, `IP_PROTO` (number, `TCP`, `UDP`, `ICMP`), `IPV4_SRC`, `IPV4_DST`, `IPV6_SRC`, `IPV6_DST`, `TCP_SRC`, `TCP_DST`, `UDP_SRC`, `UDP_DST`, `IP_DSCP`, `ICMPV4_TYPE`, `ICMPV4_CODE`.

Prerequisites are added for you: `IPV4_DST` adds `ETH_TYPE=0x0800`, `TCP_DST` adds `IP_PROTO=6`, and so on. IPv4 addresses without a prefix are treated as /32. Each criterion type may appear only once.

## Actions

`OUTPUT=<port|CONTROLLER|FLOOD|NORMAL|IN_PORT|ALL|LOCAL>`, `DROP`, `TABLE=<id>`, `SET_VLAN=<id>`, `POP_VLAN`, `SET_ETH_SRC=<mac>`, `SET_ETH_DST=<mac>`.

## Examples

Block all IPv4 traffic from 10.0.0.1 to 10.0.0.2 on s1:
```
add-flow deviceId=of:0000000000000001
         match=["IPV4_SRC=10.0.0.1", "IPV4_DST=10.0.0.2"]
         actions=["DROP"]
```

Block SSH towards a server:
```
add-flow deviceId=of:0000000000000001
         match=["IPV4_DST=10.0.0.3", "TCP_DST=22"]
         actions=["DROP"]
```

Static forwarding, port 1 to port 2:
```
add-flow deviceId=of:0000000000000001
         match=["IN_PORT=1"]
         actions=["OUTPUT=2"]
```

Temporary rule that disappears after 60 s of inactivity:
```
add-flow deviceId=of:0000000000000001
         match=["IPV4_DST=10.0.0.4"] actions=["OUTPUT=3"]
         permanent=false timeoutSec=60
```

Send ICMP to the controller for inspection:
```
add-flow deviceId=of:0000000000000001
         match=["IP_PROTO=ICMP"] actions=["OUTPUT=CONTROLLER"]
```

## Checks before adding a rule

- The output port exists and is enabled (`get-device`).
- No existing higher-priority rule already matches the same traffic (`list-flows deviceId=...`).
- For a block between two hosts, a rule on the edge switch of the source host is usually enough (`get-host` gives its attachment point).
