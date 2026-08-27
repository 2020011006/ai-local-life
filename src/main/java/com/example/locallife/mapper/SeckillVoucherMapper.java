package com.example.locallife.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.locallife.domain.SeckillVoucher;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SeckillVoucherMapper extends BaseMapper<SeckillVoucher> {

    @Update("UPDATE seckill_voucher SET stock = stock - 1 WHERE id = #{id} AND stock > 0")
    int deductStock(@Param("id") Long voucherId);
}

