package com.example.locallife.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.locallife.common.BusinessException;
import com.example.locallife.domain.SeckillVoucher;
import com.example.locallife.dto.VoucherCreateRequest;
import com.example.locallife.mapper.MerchantMapper;
import com.example.locallife.mapper.SeckillVoucherMapper;
import com.example.locallife.seckill.SeckillQualificationGate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class VoucherService {
    private final SeckillVoucherMapper voucherMapper;
    private final MerchantMapper merchantMapper;
    private final SeckillQualificationGate qualificationGate;

    public VoucherService(SeckillVoucherMapper voucherMapper,
                          MerchantMapper merchantMapper,
                          SeckillQualificationGate qualificationGate) {
        this.voucherMapper = voucherMapper;
        this.merchantMapper = merchantMapper;
        this.qualificationGate = qualificationGate;
    }

    public List<SeckillVoucher> list(Long merchantId) {
        LambdaQueryWrapper<SeckillVoucher> wrapper = new LambdaQueryWrapper<>();
        if (merchantId != null) {
            wrapper.eq(SeckillVoucher::getMerchantId, merchantId);
        }
        return voucherMapper.selectList(wrapper.orderByAsc(SeckillVoucher::getId));
    }

    @Transactional
    public SeckillVoucher create(VoucherCreateRequest request) {
        if (!request.endTime().isAfter(request.beginTime())) {
            throw new BusinessException("INVALID_VOUCHER_TIME", "结束时间必须晚于开始时间", HttpStatus.BAD_REQUEST);
        }
        if (merchantMapper.selectById(request.merchantId()) == null) {
            throw new BusinessException("MERCHANT_NOT_FOUND", "商家不存在", HttpStatus.NOT_FOUND);
        }
        SeckillVoucher voucher = new SeckillVoucher();
        voucher.setMerchantId(request.merchantId());
        voucher.setTitle(request.title());
        voucher.setPrice(request.price());
        voucher.setStock(request.stock());
        voucher.setBeginTime(request.beginTime());
        voucher.setEndTime(request.endTime());
        voucher.setCreatedAt(LocalDateTime.now());
        voucherMapper.insert(voucher);
        qualificationGate.initialize(voucher);
        return voucher;
    }
}

