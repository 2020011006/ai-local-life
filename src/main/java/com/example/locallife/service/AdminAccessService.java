package com.example.locallife.service;

import com.example.locallife.common.BusinessException;
import com.example.locallife.config.AdminProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class AdminAccessService {
    private final byte[] configuredKey;

    public AdminAccessService(AdminProperties properties) {
        this.configuredKey = properties.key() == null
                ? new byte[0]
                : properties.key().getBytes(StandardCharsets.UTF_8);
    }

    public void requireValidKey(String providedKey) {
        byte[] candidate = providedKey == null
                ? new byte[0]
                : providedKey.getBytes(StandardCharsets.UTF_8);
        if (configuredKey.length == 0 || !MessageDigest.isEqual(configuredKey, candidate)) {
            throw new BusinessException("ADMIN_UNAUTHORIZED", "管理员口令不正确", HttpStatus.UNAUTHORIZED);
        }
    }
}
