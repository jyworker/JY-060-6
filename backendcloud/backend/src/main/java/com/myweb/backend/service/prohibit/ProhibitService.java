package com.myweb.backend.service.prohibit;

import java.util.Map;

public interface ProhibitService {
     String addUserViolationNum(Integer userId);
     Map<String, Object> checkAndExecutePunishment(Integer userId);
     String tempBanUser(Integer userId, Integer minutes, String reason);
     String permanentBanUser(Integer userId, String reason);
     String unbanUser(Integer userId, String reason);
     boolean isUserBanned(Integer userId);
     Map<String, Object> getUserBanStatus(Integer userId);
}
