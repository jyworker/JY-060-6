# 反作弊与处罚链路系统开发对话记录

## 日期
2026-06-07

## 任务需求
从零实现一套服务端反作弊与处罚链路：
- 在 Game 线程中插入移动速度异常、攻击频率异常、坐标越界等检测点
- 将事件上报到新建的 cheat_event 表
- 扩展 ProhibitServiceImpl，按事件累计触发临时禁赛/封号并通过 WebSocket 推送通知
- 检测阈值的可配置化方案（接入 game_parameter 表）
- 误判申诉接口与审计日志

---

## 系统架构总览

```
┌─────────────────────────────────────────────────────────────┐
│                     反作弊系统架构                           │
├─────────────────────────────────────────────────────────────┤
│  WebSocket 接入层                                            │
│    ├─ set_x_y() → 坐标越界检测                               │
│    ├─ setDirection() → 移动速度检测                          │
│    └─ set_show_fireball() → 攻击频率检测                     │
├─────────────────────────────────────────────────────────────┤
│  检测服务层 (CheatDetectionService)                          │
│    ├─ checkMoveSpeed() → 速度异常检测                        │
│    ├─ checkAttackFrequency() → 频率异常检测                  │
│    └─ checkPositionBounds() → 坐标越界检测                   │
├─────────────────────────────────────────────────────────────┤
│  处罚服务层 (ProhibitService)                                │
│    ├─ checkAndExecutePunishment() → 累计触发处罚             │
│    ├─ tempBanUser() → 临时禁赛                               │
│    └─ permanentBanUser() → 永久封号                          │
├─────────────────────────────────────────────────────────────┤
│  申诉与审计层 (CheatAppealService)                           │
│    ├─ submitAppeal() → 提交申诉                              │
│    ├─ auditAppeal() → 审核申诉                               │
│    └─ getAuditLogList() → 审计日志查询                       │
└─────────────────────────────────────────────────────────────┘
```

---

## 实现的文件清单

### 数据库实体与 Mapper
| 文件路径 | 功能 |
|---------|------|
| [CheatEvent.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/pojo/CheatEvent.java) | 作弊事件实体类 |
| [CheatEventMapper.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/mapper/CheatEventMapper.java) | 作弊事件 Mapper |
| [CheatAppeal.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/pojo/CheatAppeal.java) | 申诉实体类 |
| [CheatAppealMapper.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/mapper/CheatAppealMapper.java) | 申诉 Mapper |
| [CheatAuditLog.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/pojo/CheatAuditLog.java) | 审计日志实体类 |
| [CheatAuditLogMapper.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/mapper/CheatAuditLogMapper.java) | 审计日志 Mapper |

### 检测阈值配置
| 文件路径 | 功能 |
|---------|------|
| [GameParameter.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/pojo/GameParameter.java) | 扩展了11个反作弊配置字段 |

### 核心服务
| 文件路径 | 功能 |
|---------|------|
| [CheatDetectionService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/service/cheat/CheatDetectionService.java) | 反作弊检测服务接口 |
| [CheatDetectionServiceImpl.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/service/impl/cheat/CheatDetectionServiceImpl.java) | 反作弊检测服务实现 |
| [ProhibitService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/service/prohibit/ProhibitService.java) | 处罚服务接口（扩展） |
| [ProhibitServiceImpl.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/service/impl/prohibit/ProhibitServiceImpl.java) | 处罚服务实现（扩展） |
| [CheatAppealService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/service/cheat/CheatAppealService.java) | 申诉与审计服务接口 |
| [CheatAppealServiceImpl.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/service/impl/cheat/CheatAppealServiceImpl.java) | 申诉与审计服务实现 |

### 控制器
| 文件路径 | 功能 |
|---------|------|
| [CheatController.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/controller/cheat/CheatController.java) | 反作弊与申诉 API |
| [ProhibitController.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/controller/prohibit/ProhibitController.java) | 处罚管理 API |

### WebSocket 集成
| 文件路径 | 功能 |
|---------|------|
| [WebSocketServer.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/src/main/java/com/myweb/backend/consumer/WebSocketServer.java) | 集成3个检测点 + 警告/处罚通知推送 |

### 数据库脚本
| 文件路径 | 功能 |
|---------|------|
| [cheat_system_init.sql](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-6/backendcloud/backend/sql/cheat_system_init.sql) | 数据库初始化脚本 |

---

## 核心功能说明

### 1. 三种检测类型
- **移动速度异常**：检测玩家移动速度是否超过 `max_move_speed` 阈值
- **攻击频率异常**：使用 Redis 滑动窗口统计每秒攻击次数，超过 `max_attack_frequency` 判定异常
- **坐标越界**：检测玩家坐标 (x, y) 是否在合法范围内

### 2. 可配置化阈值（game_parameter 表扩展字段）
| 字段名 | 默认值 | 说明 |
|--------|-------|------|
| `max_move_speed` | 15.0 | 最大移动速度 |
| `max_attack_frequency` | 10.0 | 每秒最大攻击次数 |
| `max_position_x` | 25.0 | X坐标最大值 |
| `max_position_y` | 13.0 | Y坐标最大值 |
| `min_position_x` | 0.0 | X坐标最小值 |
| `min_position_y` | 0.0 | Y坐标最小值 |
| `speed_violation_threshold` | 3 | 10分钟内速度异常次数触发处罚 |
| `attack_violation_threshold` | 5 | 10分钟内攻击异常次数触发处罚 |
| `position_violation_threshold` | 3 | 10分钟内坐标越界次数触发处罚 |
| `temp_ban_minutes` | 30 | 临时禁赛时长（分钟） |
| `permanent_ban_threshold` | 10 | 累计违规次数达到该值永久封号 |

### 3. 处罚链路
- 累计违规次数达到阈值 → 触发临时禁赛（Redis 自动过期）
- 总违规次数达到永久封禁阈值 → 永久封号
- 处罚时通过 WebSocket 推送 `punishment_notification` 事件
- 检测异常时推送 `cheat_warning` 警告事件

### 4. 申诉与审计
- 玩家可对作弊事件提交申诉
- 管理员审核申诉，通过后自动解封并减少违规次数
- 所有处罚和审核操作自动记录审计日志

### 5. API 接口列表

#### 反作弊与申诉接口 (`/api/cheat`)
- `POST /appeal/submit` - 提交申诉
- `GET /appeal/list` - 查询申诉列表
- `GET /appeal/detail` - 申诉详情
- `POST /appeal/audit` - 审核申诉
- `GET /audit/log` - 查询审计日志
- `GET /event/list` - 查询作弊事件列表
- `GET /statistics` - 获取玩家作弊统计

#### 处罚管理接口 (`/api/prohibit`)
- `POST /add-violation` - 增加违规次数
- `POST /check-punishment` - 检查并执行处罚
- `POST /temp-ban` - 临时禁赛
- `POST /permanent-ban` - 永久封号
- `POST /unban` - 解除封禁
- `GET /is-banned` - 检查是否被封禁
- `GET /status` - 获取封禁状态详情

---

## 编译验证
项目已通过 Maven 编译验证，无编译错误。
