package com.myweb.backend.service.impl.prohibit;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.myweb.backend.consumer.WebSocketServer;
import com.myweb.backend.mapper.CheatAuditLogMapper;
import com.myweb.backend.mapper.CheatEventMapper;
import com.myweb.backend.mapper.GameParameterMapper;
import com.myweb.backend.mapper.UserMapper;
import com.myweb.backend.pojo.CheatAuditLog;
import com.myweb.backend.pojo.CheatEvent;
import com.myweb.backend.pojo.GameParameter;
import com.myweb.backend.pojo.User;
import com.myweb.backend.service.prohibit.ProhibitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class ProhibitServiceImpl implements ProhibitService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CheatEventMapper cheatEventMapper;

    @Autowired
    private CheatAuditLogMapper cheatAuditLogMapper;

    @Autowired
    private GameParameterMapper gameParameterMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private static final String USER_BAN_KEY = "user:ban:";
    private static final String USER_TEMP_BAN_KEY = "user:tempban:";

    @Override
    public String addUserViolationNum(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "user not found";
        }
        user.setViolationNum(user.getViolationNum() + 1);
        userMapper.updateById(user);

        checkAndExecutePunishment(userId);
        return "success";
    }

    @Override
    public Map<String, Object> checkAndExecutePunishment(Integer userId) {
        Map<String, Object> result = new HashMap<>();
        User user = userMapper.selectById(userId);
        if (user == null) {
            result.put("success", false);
            result.put("message", "user not found");
            return result;
        }

        GameParameter params = getGameParameters();
        int permanentThreshold = Integer.parseInt(params.getPermanentBanThreshold());
        int tempBanMinutes = Integer.parseInt(params.getTempBanMinutes());

        int violationCount = user.getViolationNum();
        int recentViolations = getRecentViolationCount(userId);

        result.put("userId", userId);
        result.put("totalViolations", violationCount);
        result.put("recentViolations", recentViolations);

        int speedThreshold = Integer.parseInt(params.getSpeedViolationThreshold());
        int attackThreshold = Integer.parseInt(params.getAttackViolationThreshold());
        int positionThreshold = Integer.parseInt(params.getPositionViolationThreshold());

        int speedViolations = getCheatViolationCount(userId, "MOVE_SPEED_ABNORMAL");
        int attackViolations = getCheatViolationCount(userId, "ATTACK_FREQUENCY_ABNORMAL");
        int positionViolations = getCheatViolationCount(userId, "POSITION_OUT_OF_BOUNDS");

        boolean shouldTempBan = false;
        boolean shouldPermanentBan = false;
        String reason = "";

        if (violationCount >= permanentThreshold) {
            shouldPermanentBan = true;
            reason = "累计违规次数达到永久封禁阈值: " + violationCount + "/" + permanentThreshold;
        } else if (speedViolations >= speedThreshold) {
            shouldTempBan = true;
            reason = "移动速度异常次数: " + speedViolations + "/" + speedThreshold;
        } else if (attackViolations >= attackThreshold) {
            shouldTempBan = true;
            reason = "攻击频率异常次数: " + attackViolations + "/" + attackThreshold;
        } else if (positionViolations >= positionThreshold) {
            shouldTempBan = true;
            reason = "坐标越界次数: " + positionViolations + "/" + positionThreshold;
        }

        if (shouldPermanentBan) {
            permanentBanUser(userId, reason);
            result.put("action", "PERMANENT_BAN");
            result.put("reason", reason);
        } else if (shouldTempBan) {
            tempBanUser(userId, tempBanMinutes, reason);
            result.put("action", "TEMP_BAN");
            result.put("durationMinutes", tempBanMinutes);
            result.put("reason", reason);
        } else {
            result.put("action", "NONE");
            result.put("message", "未达到处罚阈值");
        }

        sendPunishmentNotification(userId, result);
        return result;
    }

    @Override
    public String tempBanUser(Integer userId, Integer minutes, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "user not found";
        }

        String key = USER_TEMP_BAN_KEY + userId;
        redisTemplate.opsForValue().set(key, reason, minutes, TimeUnit.MINUTES);

        user.setStatus(0);
        userMapper.updateById(user);

        recordAuditLog(null, userId, "TEMP_BAN", "临时禁赛 " + minutes + " 分钟, 原因: " + reason);
        return "success";
    }

    @Override
    public String permanentBanUser(Integer userId, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "user not found";
        }

        String key = USER_BAN_KEY + userId;
        redisTemplate.opsForValue().set(key, reason);

        user.setStatus(-1);
        userMapper.updateById(user);

        recordAuditLog(null, userId, "PERMANENT_BAN", "永久封号, 原因: " + reason);
        return "success";
    }

    @Override
    public String unbanUser(Integer userId, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "user not found";
        }

        redisTemplate.delete(USER_BAN_KEY + userId);
        redisTemplate.delete(USER_TEMP_BAN_KEY + userId);

        user.setStatus(1);
        userMapper.updateById(user);

        recordAuditLog(null, userId, "UNBAN", "解除封禁, 原因: " + reason);
        return "success";
    }

    @Override
    public boolean isUserBanned(Integer userId) {
        String permanentBan = redisTemplate.opsForValue().get(USER_BAN_KEY + userId);
        if (permanentBan != null) {
            return true;
        }
        String tempBan = redisTemplate.opsForValue().get(USER_TEMP_BAN_KEY + userId);
        return tempBan != null;
    }

    @Override
    public Map<String, Object> getUserBanStatus(Integer userId) {
        Map<String, Object> status = new HashMap<>();
        User user = userMapper.selectById(userId);
        if (user == null) {
            status.put("exists", false);
            return status;
        }

        status.put("exists", true);
        status.put("userId", userId);
        status.put("username", user.getUsername());
        status.put("violationNum", user.getViolationNum());
        status.put("status", user.getStatus());

        String permanentBanReason = redisTemplate.opsForValue().get(USER_BAN_KEY + userId);
        String tempBanReason = redisTemplate.opsForValue().get(USER_TEMP_BAN_KEY + userId);
        Long tempBanRemaining = redisTemplate.getExpire(USER_TEMP_BAN_KEY + userId, TimeUnit.MINUTES);

        status.put("isPermanentBanned", permanentBanReason != null);
        status.put("isTempBanned", tempBanReason != null);
        status.put("permanentBanReason", permanentBanReason);
        status.put("tempBanReason", tempBanReason);
        status.put("tempBanRemainingMinutes", tempBanRemaining);

        return status;
    }

    private GameParameter getGameParameters() {
        QueryWrapper<GameParameter> queryWrapper = new QueryWrapper<>();
        queryWrapper.last("LIMIT 1");
        return gameParameterMapper.selectOne(queryWrapper);
    }

    private int getRecentViolationCount(Integer userId) {
        QueryWrapper<CheatEvent> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.gt("create_time", new Date(System.currentTimeMillis() - 30 * 60 * 1000));
        return cheatEventMapper.selectCount(queryWrapper).intValue();
    }

    private int getCheatViolationCount(Integer userId, String eventType) {
        QueryWrapper<CheatEvent> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.eq("event_type", eventType);
        queryWrapper.gt("create_time", new Date(System.currentTimeMillis() - 10 * 60 * 1000));
        return cheatEventMapper.selectCount(queryWrapper).intValue();
    }

    private void sendPunishmentNotification(Integer userId, Map<String, Object> punishmentInfo) {
        if (WebSocketServer.users.containsKey(userId)) {
            JSONObject resp = new JSONObject();
            resp.put("event", "punishment_notification");
            resp.put("data", punishmentInfo);
            WebSocketServer.users.get(userId).sendMessage(resp.toJSONString());
        }
    }

    private void recordAuditLog(Integer operatorId, Integer targetUserId, String action, String detail) {
        CheatAuditLog log = new CheatAuditLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorId != null ? "系统" : "系统自动");
        log.setTargetUserId(targetUserId);
        log.setAction(action);
        log.setDetail(detail);
        log.setCreateTime(new Date());
        log.setIp("127.0.0.1");
        cheatAuditLogMapper.insert(log);
    }
}
