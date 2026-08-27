package com.example.locallife.seckill;

import com.example.locallife.mapper.SeckillVoucherMapper;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class VoucherStockInitializer implements ApplicationRunner {
    private final SeckillVoucherMapper voucherMapper;
    private final SeckillQualificationGate qualificationGate;

    public VoucherStockInitializer(SeckillVoucherMapper voucherMapper,
                                   SeckillQualificationGate qualificationGate) {
        this.voucherMapper = voucherMapper;
        this.qualificationGate = qualificationGate;
    }

    @Override
    public void run(ApplicationArguments args) {
        voucherMapper.selectList(null).forEach(qualificationGate::initialize);
    }
}

