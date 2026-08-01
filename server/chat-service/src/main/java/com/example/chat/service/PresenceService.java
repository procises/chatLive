package com.example.chat.service;

import com.example.chat.dto.OnlineUserDto;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class PresenceService {

    private static final String ONLINE_KEY = "chat:online";
    private static final String USER_PREFIX = "chat:user:";

    private final StringRedisTemplate redis;

    public PresenceService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void addOnline(Long userId, String nickname) {
        redis.opsForSet().add(ONLINE_KEY, String.valueOf(userId));
        redis.opsForHash().put(USER_PREFIX + userId, "nickname", nickname);
    }

    public void removeOnline(Long userId) {
        redis.opsForSet().remove(ONLINE_KEY, String.valueOf(userId));
        redis.delete(USER_PREFIX + userId);
    }

    public List<OnlineUserDto> onlineUsers() {
        Set<String> ids = redis.opsForSet().members(ONLINE_KEY);
        List<OnlineUserDto> users = new ArrayList<>();
        if (ids == null) {
            return users;
        }
        for (String id : ids) {
            Object nickname = redis.opsForHash().get(USER_PREFIX + id, "nickname");
            if (nickname != null) {
                users.add(new OnlineUserDto(Long.valueOf(id), nickname.toString()));
            }
        }
        users.sort(Comparator.comparing(OnlineUserDto::id));
        return users;
    }
}
