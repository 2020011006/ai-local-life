package com.example.locallife.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.locallife.cache.MerchantBloomFilter;
import com.example.locallife.cache.MerchantCacheService;
import com.example.locallife.common.BusinessException;
import com.example.locallife.domain.Merchant;
import com.example.locallife.dto.MerchantCreateRequest;
import com.example.locallife.dto.MerchantUpdateRequest;
import com.example.locallife.mapper.MerchantMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MerchantService {
    private final MerchantMapper merchantMapper;
    private final MerchantCacheService cacheService;
    private final MerchantBloomFilter bloomFilter;

    public MerchantService(MerchantMapper merchantMapper,
                           MerchantCacheService cacheService,
                           MerchantBloomFilter bloomFilter) {
        this.merchantMapper = merchantMapper;
        this.cacheService = cacheService;
        this.bloomFilter = bloomFilter;
    }

    public Merchant get(Long id) {
        return cacheService.findById(id).orElseThrow(() ->
                new BusinessException("MERCHANT_NOT_FOUND", "商家不存在", HttpStatus.NOT_FOUND));
    }

    public List<Merchant> list(String category) {
        LambdaQueryWrapper<Merchant> wrapper = new LambdaQueryWrapper<>();
        if (category != null && !category.isBlank()) {
            wrapper.eq(Merchant::getCategory, category);
        }
        wrapper.orderByAsc(Merchant::getId);
        return merchantMapper.selectList(wrapper);
    }

    @Transactional
    public Merchant create(MerchantCreateRequest request) {
        String name = request.name().trim();
        String address = request.address().trim();
        Long duplicateCount = merchantMapper.selectCount(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getName, name)
                .eq(Merchant::getAddress, address));
        if (duplicateCount > 0) {
            throw new BusinessException("MERCHANT_ALREADY_EXISTS", "同名同地址的商家已存在", HttpStatus.CONFLICT);
        }

        Merchant merchant = new Merchant();
        apply(merchant, name, request.category(), address, request.phone(), request.description(),
                request.promotion(), request.openHours());
        merchant.setUpdatedAt(LocalDateTime.now());
        merchantMapper.insert(merchant);
        bloomFilter.put(merchant.getId());
        return merchant;
    }

    @Transactional
    public Merchant update(Long id, MerchantUpdateRequest request) {
        Merchant existing = merchantMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("MERCHANT_NOT_FOUND", "商家不存在", HttpStatus.NOT_FOUND);
        }
        apply(existing, request.name(), request.category(), request.address(), request.phone(),
                request.description(), request.promotion(), request.openHours());
        existing.setUpdatedAt(LocalDateTime.now());
        merchantMapper.updateById(existing);
        cacheService.evict(id);
        bloomFilter.put(id);
        return existing;
    }

    private void apply(Merchant merchant, String name, String category, String address, String phone,
                       String description, String promotion, String openHours) {
        merchant.setName(name.trim());
        merchant.setCategory(category.trim());
        merchant.setAddress(address.trim());
        merchant.setPhone(normalizeOptional(phone));
        merchant.setDescription(normalizeOptional(description));
        merchant.setPromotion(normalizeOptional(promotion));
        merchant.setOpenHours(normalizeOptional(openHours));
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
