package com.myweb.backend.service.impl.cheat;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.myweb.backend.mapper.CheatEventMapper;
import com.myweb.backend.mapper.GameParameterMapper;
import com.myweb.backend.pojo.CheatEvent;
import com.myweb.backend.pojo.GameParameter;
import com.myweb.backend.service.cheat.CheatDetectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class CheatDetectionServiceImpl implements CheatDetectionService {

    @Autowired
    private CheatEventMapper cheatEventMapper;

    @Autowired
    private GameParameterMapper gameParameterMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private final ConcurrentHashMap<Integer, Long> lastAttackTimeMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Integer> attackCountMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Double> lastPositionXMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Double> lastPositionYMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Long> lastMoveTimeMap = new ConcurrentHashMap<>();

    private static final String ATTACK_WINDOW_KEY = "cheat:attack:window:";
    private static final String SPEED_VIOLATION_KEY = "cheat:speed:count:";
    private static final String ATTACK_VIOLATION_KEY = "cheat:attack:count:";
    private static final String POSITION_VIOLATION_KEY = "cheat:position:count:";

    @Override
    public boolean checkMoveSpeed(Integer userId, Double speed, Integer gameId) {
        GameParameter params = getCheatParameters();
        double maxSpeed = Double.parseDouble(params.getMaxMoveSpeed());

        if (speed > maxSpeed) {
            CheatEvent event = new CheatEvent();
            event.setUserId(userId);
            event.setEventType("MOVE_SPEED_ABNORMAL");
            event.setEventDetail("移动速度超过限制");
            event.setValue(String.valueOf(speed));
            event.setThreshold(String.valueOf(maxSpeed));
            event.setGameId(gameId);
            event.setCreateTime(new Date());
            event.setProcessed(0);
            recordCheatEvent(event);

            incrementViolationCount(SPEED_VIOLATION_KEY + userId);
            return false;
        }
        return true;
    }

    @Override
    public boolean checkAttackFrequency(Integer userId, Long attackTime, Integer gameId) {
        GameParameter params = getCheatParameters();
        double maxFrequency = Double.parseDouble(params.getMaxAttackFrequency());

        String key = ATTACK_WINDOW_KEY + userId;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count == 1) {
            redisTemplate.expire(key, 1, TimeUnit.SECONDS);
        }

        if (count != null && count > maxFrequency) {
            CheatEvent event = new CheatEvent();
            event.setUserId(userId);
            event.setEventType("ATTACK_FREQUENCY_ABNORMAL");
            event.setEventDetail("攻击频率超过限制");
            event.setValue(String.valueOf(count));
            event.setThreshold(String.valueOf(maxFrequency));
            event.setGameId(gameId);
            event.setCreateTime(new Date());
            event.setProcessed(0);
            recordCheatEvent(event);

            incrementViolationCount(ATTACK_VIOLATION_KEY + userId);
            return false;
        }
        return true;
    }

    @Override
    public boolean checkPositionBounds(Integer userId, Double x, Double y, Integer gameId) {
        GameParameter params = getCheatParameters();
        double maxX = Double.parseDouble(params.getMaxPositionX());
        double maxY = Double.parseDouble(params.getMaxPositionY());
        double minX = Double.parseDouble(params.getMinPositionX());
        double minY = Double.parseDouble(params.getMinPositionY());

        if (x > maxX || x < minX || y > maxY || y < minY) {
            CheatEvent event = new CheatEvent();
            event.setUserId(userId);
            event.setEventType("POSITION_OUT_OF_BOUNDS");
            event.setEventDetail("坐标越界");
            event.setValue(x + "," + y);
            event.setThreshold("X:[" + minX + "," + maxX + "], Y:[" + minY + "," + maxY + "]");
            event.setGameId(gameId);
            event.setCreateTime(new Date());
            event.setProcessed(0);
            recordCheatEvent(event);

            incrementViolationCount(POSITION_VIOLATION_KEY + userId);
            return false;
        }
        return true;
    }

    @Override
    public void recordCheatEvent(CheatEvent event) {
        cheatEventMapper.insert(event);
    }

    @Override
    public GameParameter getCheatParameters() {
        QueryWrapper<GameParameter> queryWrapper = new QueryWrapper<>();
        queryWrapper.last("LIMIT 1");
        return gameParameterMapper.selectOne(queryWrapper);
    }

    private void incrementViolationCount(String key) {
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, 10, TimeUnit.MINUTES);
    }

    public int getViolationCount(Integer userId, String type) {
        String key = "cheat:" + type + ":count:" + userId;
        String count = redisTemplate.opsForValue().get(key);
        return count != null ? Integer.parseInt(count) : 0;
    }
}
