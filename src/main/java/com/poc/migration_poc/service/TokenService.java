package com.poc.migration_poc.service;

import com.poc.migration_poc.entity.TokenStore;

public interface TokenService {
    void saveToken(TokenStore tokenStore);
    TokenStore getToken(String userId, String provider);
    boolean hasValidToken(String userId, String provider);
    void removeToken(String userId, String provider);
}
