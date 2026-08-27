package com.example.locallife.cache;

import com.example.locallife.domain.Merchant;
import com.example.locallife.mapper.MerchantMapper;
import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

@Component
public class MerchantBloomFilter implements ApplicationRunner {
    private final MerchantMapper merchantMapper;
    private final AtomicReference<BloomFilter<Long>> filter = new AtomicReference<>(newFilter());

    public MerchantBloomFilter(MerchantMapper merchantMapper) {
        this.merchantMapper = merchantMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        BloomFilter<Long> initialized = newFilter();
        merchantMapper.selectList(null).stream().map(Merchant::getId).forEach(initialized::put);
        filter.set(initialized);
    }

    public boolean mightContain(Long merchantId) {
        return filter.get().mightContain(merchantId);
    }

    public void put(Long merchantId) {
        filter.get().put(merchantId);
    }

    private static BloomFilter<Long> newFilter() {
        return BloomFilter.create(Funnels.longFunnel(), 100_000, 0.01);
    }
}

