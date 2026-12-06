# 文档索引

[English](README-en.md)

本索引把每份文档映射到它所负责的事实，不复述任何事实；归属规则见 [SPEC](SPEC-ch.md)，事实层级见 [AGENTS.md](../AGENTS.md)。

## 入口

| 文档 | 职责 |
| --- | --- |
| [README](../README-ch.md) | 项目概览与消费者快速开始 |
| [goal-and-requirements](../goal-and-requirements-ch.md) | 产品目标与范围；规格树的根 |
| [SPEC](SPEC-ch.md) | 文档、决策与证据的归属 |

## 当前事实

| 文档 | 职责 |
| --- | --- |
| [PROJECT_FACTS](PROJECT_FACTS-ch.md) | 已实现能力、契约与已验证结果 |
| [ROADMAP](ROADMAP-ch.md) | 计划范围与顺序；从不作为已实现的证据 |
| [performance-baseline.json](performance-baseline.json) | 包体积对比输入 |

## 架构与边界

| 文档 | 职责 |
| --- | --- |
| [ARCHITECTURE](ARCHITECTURE-ch.md) | 系统分层、责任矩阵与不变量 |
| [decisions](decisions/README-ch.md) | 已接受的架构决策及其历史 |
| [platforms/wechat](platforms/wechat/SPEC-ch.md) | 微信宿主子模块边界 |

## 工作流

| 文档 | 职责 |
| --- | --- |
| [DEVELOPMENT](DEVELOPMENT-ch.md) | 构建、验证与维护者工作流 |
| [CONSUMER_SETUP](CONSUMER_SETUP-ch.md) | 完整的独立消费者接入 |
| [RELEASING](RELEASING-ch.md) | 发布流程与半成品发布的恢复 |
| [Runtime SDK README](../sdk/README-ch.md) | Kotlin Multiplatform 工程中的 runtime SDK 接入 |

## 验证证据

| 文档 | 职责 |
| --- | --- |
| [TESTING](TESTING-ch.md) | 自动化层级与证据留存政策 |
| [WECHAT_CAPABILITIES](platforms/wechat/WECHAT_CAPABILITIES-ch.md) | 各能力状态与最低证据等级 |
| [WECHAT_HOST_VERIFICATION](platforms/wechat/WECHAT_HOST_VERIFICATION-ch.md) | 宿主环境、记录与证据边界 |
| [PERFORMANCE_BASELINE](PERFORMANCE_BASELINE-ch.md) | 包体积基线、测量与失败规则 |

## 模块规格

模块规格与它所约束的代码同目录，并使用相同的 `-en` / `-ch` 命名。图契约、节点身份与译文规则见 [SPEC](SPEC-ch.md)。

## 历史记录

| 文档 | 职责 |
| --- | --- |
| [logs/P1_WECHAT_ISSUE_EXECUTION_PLAN.md](../logs/P1_WECHAT_ISSUE_EXECUTION_PLAN.md) | 历史执行记录；不是当前事实来源 |

## 维护

新增文档前先确认它负责的事实，并且两种语言在同一任务内同步修改。编辑文档后运行 `./gradlew verifyDocs`。
