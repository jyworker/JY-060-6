package com.myweb.backend.service.cheat;

import com.myweb.backend.pojo.CheatEvent;
import com.myweb.backend.pojo.GameParameter;

public interface CheatDetectionService {
    boolean checkMoveSpeed(Integer userId, Double speed, Integer gameId);
    boolean checkAttackFrequency(Integer userId, Long attackTime, Integer gameId);
    boolean checkPositionBounds(Integer userId, Double x, Double y, Integer gameId);
    void recordCheatEvent(CheatEvent event);
    GameParameter getCheatParameters();
}
