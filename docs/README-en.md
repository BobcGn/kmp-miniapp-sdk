# Documentation Index

[中文](README-ch.md)

This index maps each document to the responsibility it owns. It restates no facts; ownership rules are in [SPEC](SPEC-en.md) and the fact hierarchy is in [AGENTS.md](../AGENTS.md).

## Entry points

| Document | Responsibility |
| --- | --- |
| [README](../README-en.md) | Project overview and consumer Quick Start |
| [goal-and-requirements](../goal-and-requirements-en.md) | Product goal and scope; the spec-tree root |
| [SPEC](SPEC-en.md) | Documentation, decision and evidence ownership |

## Current facts

| Document | Responsibility |
| --- | --- |
| [PROJECT_FACTS](PROJECT_FACTS-en.md) | Implemented capabilities, contracts and verified results |
| [ROADMAP](ROADMAP-en.md) | Planned scope and sequencing; never evidence of implementation |
| [performance-baseline.json](performance-baseline.json) | Bundle-size comparison input |

## Architecture and boundaries

| Document | Responsibility |
| --- | --- |
| [ARCHITECTURE](ARCHITECTURE-en.md) | System layers, responsibility matrix and invariants |
| [decisions](decisions/README-en.md) | Accepted architecture decisions and their history |
| [platforms/wechat](platforms/wechat/SPEC-en.md) | WeChat host submodule boundaries |

## Workflows

| Document | Responsibility |
| --- | --- |
| [DEVELOPMENT](DEVELOPMENT-en.md) | Build, verification and maintainer workflows |
| [CONSUMER_SETUP](CONSUMER_SETUP-en.md) | Complete standalone consumer integration |
| [RELEASING](RELEASING-en.md) | Publication procedure and recovery of a partial release |
| [Runtime SDK README](../sdk/README-en.md) | Runtime SDK integration in a Kotlin Multiplatform project |

## Verification evidence

| Document | Responsibility |
| --- | --- |
| [TESTING](TESTING-en.md) | Automation levels and evidence retention policy |
| [WECHAT_CAPABILITIES](platforms/wechat/WECHAT_CAPABILITIES-en.md) | Per-capability status and minimum evidence level |
| [WECHAT_HOST_VERIFICATION](platforms/wechat/WECHAT_HOST_VERIFICATION-en.md) | Host environments, records and evidence limits |
| [PERFORMANCE_BASELINE](PERFORMANCE_BASELINE-en.md) | Bundle-size baseline, measurement and failure rule |

## Module specifications

Module specs sit beside the code they govern and follow the same `-en` / `-ch` naming. The graph contract, node identity and translation rule are in [SPEC](SPEC-en.md).

## Historical records

| Document | Responsibility |
| --- | --- |
| [logs/P1_WECHAT_ISSUE_EXECUTION_PLAN.md](../logs/P1_WECHAT_ISSUE_EXECUTION_PLAN.md) | Historical execution record; not a current fact source |

## Maintenance

A new document needs an owning responsibility before it is written, and both language versions change in the same task. Run `./gradlew verifyDocs` after editing documentation.
