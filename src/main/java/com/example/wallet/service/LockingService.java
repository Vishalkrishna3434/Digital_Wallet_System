package com.example.wallet.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

@Service
public class LockingService {
    private final StringRedisTemplate redisTemplate;

    //Atomic check-and-delete Lua Script
    private static final String UNLOCK_LUA_SCRIPT = """
            if redis.call('get',KEYS[1]) == ARGV[1] then
              return  redis.call('del',KEYS[1])
            else
              return 0
            end""";

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(UNLOCK_LUA_SCRIPT, Long.class);

    public LockingService(StringRedisTemplate redisTemplate){
      this.redisTemplate=redisTemplate;
    }

    public String lockWallet(Long walletId){
        if (walletId == null || walletId <= 0) {
            throw new IllegalArgumentException("Invalid wallet ID");
        }
        String resource = "wallet_Lock_"+walletId;
        String token = UUID.randomUUID().toString();
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(resource,token, Duration.ofSeconds(30));
        return (Boolean.TRUE.equals(acquired)) ? token : null;
    }

    public boolean unlockWallet(Long walletId,String token){
        if(token==null) return false;
        String resource = "wallet_Lock_"+walletId;
        Long result = redisTemplate.execute(UNLOCK_SCRIPT, Collections.singletonList(resource),token);
        return Long.valueOf(1L).equals(result);
    }
}
