package com.myweb.backend.service.cheat;

import java.util.Map;

public interface CheatAppealService {
    Map<String, Object> submitAppeal(Integer userId, Integer eventId, String reason, String evidence);
    Map<String, Object> getAppealList(Integer userId, Integer page, Integer size);
    Map<String, Object> getAppealDetail(Integer appealId);
    Map<String, Object> auditAppeal(Integer auditorId, Integer appealId, Integer status, String auditResult);
    Map<String, Object> getAuditLogList(Integer page, Integer size, String action);
    Map<String, Object> getCheatEventList(Integer userId, Integer page, Integer size);
    Map<String, Object> getCheatStatistics(Integer userId);
}
