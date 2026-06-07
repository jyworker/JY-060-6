-- ========================================
-- 反作弊系统数据库初始化脚本
-- ========================================

-- 1. 创建作弊事件表
CREATE TABLE IF NOT EXISTS `cheat_event` (
    `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `user_id` INT NOT NULL COMMENT '用户ID',
    `event_type` VARCHAR(50) NOT NULL COMMENT '事件类型: MOVE_SPEED_ABNORMAL/ATTACK_FREQUENCY_ABNORMAL/POSITION_OUT_OF_BOUNDS',
    `event_detail` VARCHAR(255) DEFAULT NULL COMMENT '事件详情描述',
    `value` DOUBLE DEFAULT NULL COMMENT '检测值',
    `threshold` VARCHAR(100) DEFAULT NULL COMMENT '阈值',
    `game_id` INT DEFAULT NULL COMMENT '游戏ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `processed` TINYINT DEFAULT 0 COMMENT '是否已处理: 0-未处理 1-已处理',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_event_type` (`event_type`),
    INDEX `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作弊事件表';

-- 2. 创建申诉表
CREATE TABLE IF NOT EXISTS `cheat_appeal` (
    `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `user_id` INT NOT NULL COMMENT '申诉用户ID',
    `event_id` INT NOT NULL COMMENT '对应的作弊事件ID',
    `reason` TEXT NOT NULL COMMENT '申诉理由',
    `evidence` TEXT DEFAULT NULL COMMENT '申诉证据',
    `status` TINYINT DEFAULT 0 COMMENT '状态: 0-待审核 1-申诉通过 2-申诉驳回',
    `auditor_id` INT DEFAULT NULL COMMENT '审核人ID',
    `audit_result` TEXT DEFAULT NULL COMMENT '审核结果',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_event_id` (`event_id`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作弊申诉表';

-- 3. 创建审计日志表
CREATE TABLE IF NOT EXISTS `cheat_audit_log` (
    `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `operator_id` INT DEFAULT NULL COMMENT '操作人ID',
    `operator_name` VARCHAR(50) DEFAULT NULL COMMENT '操作人名称',
    `target_user_id` INT NOT NULL COMMENT '目标用户ID',
    `action` VARCHAR(50) NOT NULL COMMENT '操作类型: TEMP_BAN/PERMANENT_BAN/UNBAN/APPEAL_AUDIT',
    `detail` TEXT DEFAULT NULL COMMENT '操作详情',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `ip` VARCHAR(50) DEFAULT NULL COMMENT '操作IP',
    INDEX `idx_target_user_id` (`target_user_id`),
    INDEX `idx_action` (`action`),
    INDEX `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='反作弊审计日志表';

-- 4. 扩展 game_parameter 表，添加反作弊相关配置字段
ALTER TABLE `game_parameter` 
    ADD COLUMN IF NOT EXISTS `max_move_speed` VARCHAR(20) DEFAULT '15.0' COMMENT '最大移动速度阈值',
    ADD COLUMN IF NOT EXISTS `max_attack_frequency` VARCHAR(20) DEFAULT '10.0' COMMENT '每秒最大攻击频率阈值',
    ADD COLUMN IF NOT EXISTS `max_position_x` VARCHAR(20) DEFAULT '25.0' COMMENT 'X坐标最大值',
    ADD COLUMN IF NOT EXISTS `max_position_y` VARCHAR(20) DEFAULT '13.0' COMMENT 'Y坐标最大值',
    ADD COLUMN IF NOT EXISTS `min_position_x` VARCHAR(20) DEFAULT '0.0' COMMENT 'X坐标最小值',
    ADD COLUMN IF NOT EXISTS `min_position_y` VARCHAR(20) DEFAULT '0.0' COMMENT 'Y坐标最小值',
    ADD COLUMN IF NOT EXISTS `speed_violation_threshold` VARCHAR(10) DEFAULT '3' COMMENT '速度异常达到该次数触发处罚',
    ADD COLUMN IF NOT EXISTS `attack_violation_threshold` VARCHAR(10) DEFAULT '5' COMMENT '攻击频率异常达到该次数触发处罚',
    ADD COLUMN IF NOT EXISTS `position_violation_threshold` VARCHAR(10) DEFAULT '3' COMMENT '坐标越界达到该次数触发处罚',
    ADD COLUMN IF NOT EXISTS `temp_ban_minutes` VARCHAR(10) DEFAULT '30' COMMENT '临时禁赛时长(分钟)',
    ADD COLUMN IF NOT EXISTS `permanent_ban_threshold` VARCHAR(10) DEFAULT '10' COMMENT '累计违规次数达到该值永久封号';

-- 5. 初始化反作弊参数（如果game_parameter表已有数据则更新，否则插入）
-- 注意：根据实际情况调整以下参数值
UPDATE `game_parameter` SET
    `max_move_speed` = '15.0',
    `max_attack_frequency` = '10.0',
    `max_position_x` = '25.0',
    `max_position_y` = '13.0',
    `min_position_x` = '0.0',
    `min_position_y` = '0.0',
    `speed_violation_threshold` = '3',
    `attack_violation_threshold` = '5',
    `position_violation_threshold` = '3',
    `temp_ban_minutes` = '30',
    `permanent_ban_threshold` = '10'
WHERE id = 1;

-- 如果不存在id=1的记录则插入
INSERT IGNORE INTO `game_parameter` (
    `id`, `row_num`, `col_num`, `eps`, `inner_walls_count`, `inner_water_count`,
    `init_enemy_count_simple`, `init_enemy_count_normal`, `init_enemy_count_hard`,
    `game_over_time_simple`, `game_over_time_normal`, `game_over_time_hard`,
    `prop_cooling_time`, `init_hp`, `init_speed`, `enemy_protect_time`, `boom_render_time`,
    `enemy_damage_normal`, `enemy_damage_hard`, `enemy_speed_hard`,
    `max_move_speed`, `max_attack_frequency`, `max_position_x`, `max_position_y`,
    `min_position_x`, `min_position_y`, `speed_violation_threshold`,
    `attack_violation_threshold`, `position_violation_threshold`,
    `temp_ban_minutes`, `permanent_ban_threshold`
) VALUES (
    1, '13', '25', '5', '40', '20',
    '10', '15', '20',
    '180', '150', '120',
    '10', '100', '5', '3', '1',
    '10', '20', '3',
    '15.0', '10.0', '25.0', '13.0',
    '0.0', '0.0', '3', '5', '3', '30', '10'
);

-- ========================================
-- 配置说明：
-- ========================================
-- max_move_speed: 最大移动速度，超过该值判定为速度异常
-- max_attack_frequency: 每秒最大攻击次数，超过该值判定为攻击频率异常
-- max_position_x/max_position_y/min_position_x/min_position_y: 合法坐标范围
-- speed_violation_threshold: 10分钟内速度异常次数达到该值，触发临时禁赛
-- attack_violation_threshold: 10分钟内攻击频率异常次数达到该值，触发临时禁赛
-- position_violation_threshold: 10分钟内坐标越界次数达到该值，触发临时禁赛
-- temp_ban_minutes: 临时禁赛时长（分钟）
-- permanent_ban_threshold: 总违规次数达到该值，触发永久封号
