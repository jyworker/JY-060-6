package com.myweb.backend.controller.prohibit;

import com.myweb.backend.service.prohibit.ProhibitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/prohibit")
public class ProhibitController {

    @Autowired
    private ProhibitService prohibitService;

    @PostMapping("/add-violation")
    public String addViolation(@RequestParam Integer userId) {
        return prohibitService.addUserViolationNum(userId);
    }

    @PostMapping("/check-punishment")
    public Map<String, Object> checkPunishment(@RequestParam Integer userId) {
        return prohibitService.checkAndExecutePunishment(userId);
    }

    @PostMapping("/temp-ban")
    public String tempBan(
            @RequestParam Integer userId,
            @RequestParam Integer minutes,
            @RequestParam String reason) {
        return prohibitService.tempBanUser(userId, minutes, reason);
    }

    @PostMapping("/permanent-ban")
    public String permanentBan(
            @RequestParam Integer userId,
            @RequestParam String reason) {
        return prohibitService.permanentBanUser(userId, reason);
    }

    @PostMapping("/unban")
    public String unban(
            @RequestParam Integer userId,
            @RequestParam String reason) {
        return prohibitService.unbanUser(userId, reason);
    }

    @GetMapping("/is-banned")
    public boolean isBanned(@RequestParam Integer userId) {
        return prohibitService.isUserBanned(userId);
    }

    @GetMapping("/status")
    public Map<String, Object> getBanStatus(@RequestParam Integer userId) {
        return prohibitService.getUserBanStatus(userId);
    }
}
