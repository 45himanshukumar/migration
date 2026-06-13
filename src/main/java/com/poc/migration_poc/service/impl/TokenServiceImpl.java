package com.poc.migration_poc.service.impl;

import com.poc.migration_poc.entity.TokenStore;
import com.poc.migration_poc.exception.TokenException;
import com.poc.migration_poc.service.TokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;


@Service
@Slf4j
public class TokenServiceImpl implements TokenService {

    private final ConcurrentHashMap<String, TokenStore> tokenMap = new ConcurrentHashMap<>();

    @Override
    public void saveToken(TokenStore tokenStore) {
        String key = buildKey(tokenStore.getUserId(), tokenStore.getProvider());
        tokenMap.put(key, tokenStore);
        log.debug("Token saved for user={} provider={}", tokenStore.getUserId(), tokenStore.getProvider());
    }

    @Override
    public TokenStore getToken(String userId, String provider) {
        String key = buildKey(userId, provider);
        TokenStore token = tokenMap.get(key);
        if (token == null) {
            throw new TokenException("No token found for user: " + userId + ", provider: " + provider);
        }
        if (token.isExpired()) {
            log.warn("Token expired for user={} provider={}", userId, provider);
            throw new TokenException("Token expired for user: " + userId + ". Please re-authenticate.");
        }
        return token;
    }

    @Override
    public boolean hasValidToken(String userId, String provider) {
        try {
            getToken(userId, provider);
            return true;
        } catch (TokenException e) {
            return false;
        }
    }

    @Override
    public void removeToken(String userId, String provider) {
        tokenMap.remove(buildKey(userId, provider));
        log.debug("Token removed for user={} provider={}", userId, provider);
    }

    private String buildKey(String userId, String provider) {
        return userId + ":" + provider;
    }
}
