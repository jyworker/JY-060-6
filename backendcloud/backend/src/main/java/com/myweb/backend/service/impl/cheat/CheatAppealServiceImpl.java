package com.myweb.backend.service.impl.cheat;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.myweb.backend.mapper.CheatAppealMapper;
import com.myweb.backend.mapper.CheatAuditLogMapper;
import com.myweb.backend.mapper.CheatEventMapper;
import com.myweb.backend.mapper.UserMapper;
import com.myweb.backend.pojo.CheatAppeal;
import com.myweb.backend.pojo.CheatAuditLog;
import com.myweb.backend.pojo.CheatEvent;
import com.myweb.backend.pojo.User;
import com.myweb.backend.service.cheat.CheatAppealService;
import com.myweb.backend.service.prohibit.ProhibitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CheatAppealServiceImpl implements CheatAppealService {

    @Autowired
    private CheatAppealMapper cheatAppealMapper;

    @Autowired
    private CheatAuditLogMapper cheatAuditLogMapper;

    @Autowired
    private CheatEventMapper cheatEventMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProhibitService prohibitService;

    @Override
    public Map<String, Object> submitAppeal(Integer userId, Integer eventId, String reason, String evidence) {
        Map<String, Object> result = new HashMap<>();

        CheatEvent event = cheatEventMapper.selectById(eventId);
        if (event == null || !event.getUserId().equals(userId)) {
            result.put("success", false);
            result.put("message", "作弊事件不存在");
            return result;
        }

        QueryWrapper<CheatAppeal> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("event_id", eventId);
        queryWrapper.eq("user_id", userId);
        if (cheatAppealMapper.selectCount(queryWrapper) > 0) {
            result.put("success", false);
            result.put("message", "该事件已提交过申诉");
            return result;
        }

        CheatAppeal appeal = new CheatAppeal();
        appeal.setUserId(userId);
        appeal.setEventId(eventId);
        appeal.setReason(reason);
        appeal.setEvidence(evidence);
        appeal.setStatus(0);
        appeal.setCreateTime(new Date());
        cheatAppealMapper.insert(appeal);

        result.put("success", true);
        result.put("message", "申诉提交成功");
        result.put("appealId", appeal.getId());
        return result;
    }

    @Override
    public Map<String, Object> getAppealList(Integer userId, Integer page, Integer size) {
        Map<String, Object> result = new HashMap<>();
        Page<CheatAppeal> appealPage = new Page<>(page, size);

        QueryWrapper<CheatAppeal> queryWrapper = new QueryWrapper<>();
        if (userId != null) {
            queryWrapper.eq("user_id", userId);
        }
        queryWrapper.orderByDesc("create_time");

        Page<CheatAppeal> resultPage = cheatAppealMapper.selectPage(appealPage, queryWrapper);
        result.put("success", true);
        result.put("data", resultPage.getRecords());
        result.put("total", resultPage.getTotal());
        result.put("page", page);
        result.put("size", size);
        return result;
    }

    @Override
    public Map<String, Object> getAppealDetail(Integer appealId) {
        Map<String, Object> result = new HashMap<>();
        CheatAppeal appeal = cheatAppealMapper.selectById(appealId);
        if (appeal == null) {
            result.put("success", false);
            result.put("message", "申诉不存在");
            return result;
        }

        CheatEvent event = cheatEventMapper.selectById(appeal.getEventId());
        User user = userMapper.selectById(appeal.getUserId());

        result.put("success", true);
        result.put("appeal", appeal);
        result.put("event", event);
        result.put("user", user != null ? user.getUsername() : "未知用户");
        return result;
    }

    @Override
    public Map<String, Object> auditAppeal(Integer auditorId, Integer appealId, Integer status, String auditResult) {
        Map<String, Object> result = new HashMap<>();
        CheatAppeal appeal = cheatAppealMapper.selectById(appealId);
        if (appeal == null) {
            result.put("success", false);
            result.put("message", "申诉不存在");
            return result;
        }

        if (appeal.getStatus() != 0) {
            result.put("success", false);
            result.put("message", "该申诉已审核");
            return result;
        }

        appeal.setStatus(status);
        appeal.setAuditorId(auditorId);
        appeal.setAuditResult(auditResult);
        appeal.setAuditTime(new Date());
        cheatAppealMapper.updateById(appeal);

        if (status == 1) {
            prohibitService.unbanUser(appeal.getUserId(), "申诉成功，误判解除");
            User user = userMapper.selectById(appeal.getUserId());
            if (user != null && user.getViolationNum() > 0) {
                user.setViolationNum(Math.max(0, user.getViolationNum() - 1));
                userMapper.updateById(user);
            }
        }

        CheatAuditLog log = new CheatAuditLog();
        log.setOperatorId(auditorId);
        log.setOperatorName("管理员");
        log.setTargetUserId(appeal.getUserId());
        log.setAction("APPEAL_AUDIT");
        log.setDetail("审核申诉ID: " + appealId + ", 结果: " + (status == 1 ? "通过" : "驳回") + ", " + auditResult);
        log.setCreateTime(new Date());
        log.setIp("127.0.0.1");
        cheatAuditLogMapper.insert(log);

        result.put("success", true);
        result.put("message", "审核完成");
        return result;
    }

    @Override
    public Map<String, Object> getAuditLogList(Integer page, Integer size, String action) {
        Map<String, Object> result = new HashMap<>();
        Page<CheatAuditLog> logPage = new Page<>(page, size);

        QueryWrapper<CheatAuditLog> queryWrapper = new QueryWrapper<>();
        if (action != null && !action.isEmpty()) {
            queryWrapper.eq("action", action);
        }
        queryWrapper.orderByDesc("create_time");

        Page<CheatAuditLog> resultPage = cheatAuditLogMapper.selectPage(logPage, queryWrapper);
        result.put("success", true);
        result.put("data", resultPage.getRecords());
        result.put("total", resultPage.getTotal());
        result.put("page", page);
        result.put("size", size);
        return result;
    }

    @Override
    public Map<String, Object> getCheatEventList(Integer userId, Integer page, Integer size) {
        Map<String, Object> result = new HashMap<>();
        Page<CheatEvent> eventPage = new Page<>(page, size);

        QueryWrapper<CheatEvent> queryWrapper = new QueryWrapper<>();
        if (userId != null) {
            queryWrapper.eq("user_id", userId);
        }
        queryWrapper.orderByDesc("create_time");

        Page<CheatEvent> resultPage = cheatEventMapper.selectPage(eventPage, queryWrapper);
        result.put("success", true);
        result.put("data", resultPage.getRecords());
        result.put("total", resultPage.getTotal());
        result.put("page", page);
        result.put("size", size);
        return result;
    }

    @Override
    public Map<String, Object> getCheatStatistics(Integer userId) {
        Map<String, Object> result = new HashMap<>();

        QueryWrapper<CheatEvent> allWrapper = new QueryWrapper<>();
        allWrapper.eq("user_id", userId);
        int totalEvents = cheatEventMapper.selectCount(allWrapper).intValue();

        QueryWrapper<CheatEvent> speedWrapper = new QueryWrapper<>();
        speedWrapper.eq("user_id", userId);
        speedWrapper.eq("event_type", "MOVE_SPEED_ABNORMAL");
        int speedEvents = cheatEventMapper.selectCount(speedWrapper).intValue();

        QueryWrapper<CheatEvent> attackWrapper = new QueryWrapper<>();
        attackWrapper.eq("user_id", userId);
        attackWrapper.eq("event_type", "ATTACK_FREQUENCY_ABNORMAL");
        int attackEvents = cheatEventMapper.selectCount(attackWrapper).intValue();

        QueryWrapper<CheatEvent> positionWrapper = new QueryWrapper<>();
        positionWrapper.eq("user_id", userId);
        positionWrapper.eq("event_type", "POSITION_OUT_OF_BOUNDS");
        int positionEvents = cheatEventMapper.selectCount(positionWrapper).intValue();

        result.put("totalEvents", totalEvents);
        result.put("speedEvents", speedEvents);
        result.put("attackEvents", attackEvents);
        result.put("positionEvents", positionEvents);

        User user = userMapper.selectById(userId);
        if (user != null) {
            result.put("violationNum", user.getViolationNum());
        }

        result.put("banStatus", prohibitService.getUserBanStatus(userId));
        return result;
    }
}
