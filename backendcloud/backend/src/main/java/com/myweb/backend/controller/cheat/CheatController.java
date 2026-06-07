package com.myweb.backend.controller.cheat;

import com.myweb.backend.service.cheat.CheatAppealService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cheat")
public class CheatController {

    @Autowired
    private CheatAppealService cheatAppealService;

    @PostMapping("/appeal/submit")
    public Map<String, Object> submitAppeal(@RequestBody Map<String, String> params) {
        Integer userId = Integer.parseInt(params.get("userId"));
        Integer eventId = Integer.parseInt(params.get("eventId"));
        String reason = params.get("reason");
        String evidence = params.get("evidence");
        return cheatAppealService.submitAppeal(userId, eventId, reason, evidence);
    }

    @GetMapping("/appeal/list")
    public Map<String, Object> getAppealList(
            @RequestParam(required = false) Integer userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return cheatAppealService.getAppealList(userId, page, size);
    }

    @GetMapping("/appeal/detail")
    public Map<String, Object> getAppealDetail(@RequestParam Integer appealId) {
        return cheatAppealService.getAppealDetail(appealId);
    }

    @PostMapping("/appeal/audit")
    public Map<String, Object> auditAppeal(@RequestBody Map<String, String> params) {
        Integer auditorId = Integer.parseInt(params.get("auditorId"));
        Integer appealId = Integer.parseInt(params.get("appealId"));
        Integer status = Integer.parseInt(params.get("status"));
        String auditResult = params.get("auditResult");
        return cheatAppealService.auditAppeal(auditorId, appealId, status, auditResult);
    }

    @GetMapping("/audit/log")
    public Map<String, Object> getAuditLogList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String action) {
        return cheatAppealService.getAuditLogList(page, size, action);
    }

    @GetMapping("/event/list")
    public Map<String, Object> getCheatEventList(
            @RequestParam(required = false) Integer userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return cheatAppealService.getCheatEventList(userId, page, size);
    }

    @GetMapping("/statistics")
    public Map<String, Object> getCheatStatistics(@RequestParam Integer userId) {
        return cheatAppealService.getCheatStatistics(userId);
    }
}
