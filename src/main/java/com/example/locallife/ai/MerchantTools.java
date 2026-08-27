package com.example.locallife.ai;

import com.example.locallife.domain.Merchant;
import com.example.locallife.domain.SeckillVoucher;
import com.example.locallife.service.MerchantService;
import com.example.locallife.service.VoucherService;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
@Profile("prod")
public class MerchantTools {
    private final MerchantService merchantService;
    private final VoucherService voucherService;

    public MerchantTools(MerchantService merchantService, VoucherService voucherService) {
        this.merchantService = merchantService;
        this.voucherService = voucherService;
    }

    @Tool("按商家名称或分类关键词查询商家资料、营业时间和优惠")
    public String searchMerchant(String keyword) {
        List<Merchant> matched = matchMerchants(keyword, 5);
        if (matched.isEmpty()) {
            return "没有找到匹配商家。可查询商家：" + listMerchants();
        }
        return matched.stream().map(this::describe).collect(Collectors.joining("\n"));
    }

    @Tool("列出平台当前可以查询的全部商家")
    public String listMerchants() {
        return merchantService.list(null).stream()
                .map(merchant -> merchant.getName() + "（" + merchant.getCategory() + "）")
                .collect(Collectors.joining("、"));
    }

    @Tool("一次查询某个商家的店内优惠、秒杀券、价格、当前数据库库存和活动时间；回答任何优惠问题前必须调用")
    public String searchVoucherOffers(String merchantKeyword) {
        List<Merchant> merchants = matchMerchants(merchantKeyword, 3);
        if (merchants.isEmpty()) {
            return "没有找到对应商家，无法查询秒杀券。可查询商家：" + listMerchants();
        }
        return merchants.stream().map(merchant -> {
            List<SeckillVoucher> vouchers = voucherService.list(merchant.getId());
            String promotion = merchant.getPromotion() == null || merchant.getPromotion().isBlank()
                    ? "暂无公开店内优惠"
                    : merchant.getPromotion();
            String voucherSummary = vouchers.isEmpty()
                    ? "当前没有秒杀券"
                    : vouchers.stream().map(this::describeVoucher).collect(Collectors.joining("\n"));
            return merchant.getName() + "：\n店内优惠=" + promotion
                    + "\n店内优惠具体使用规则=平台未提供，请联系商家确认"
                    + "\n秒杀券=\n" + voucherSummary
                    + "\n抢券入口=当前网页的‘限时优惠’区域；点击‘立即抢购’后异步排队，以页面订单状态为准";
        }).collect(Collectors.joining("\n"));
    }

    @Tool("根据用户提到的品类或需求，从平台真实商家中推荐最多三家；适合处理‘推荐一家咖啡店’等问题")
    public String recommendMerchants(String need) {
        List<Merchant> matched = matchMerchants(need, 3);
        if (matched.isEmpty()) {
            matched = merchantService.list(null).stream().limit(3).toList();
        }
        if (matched.isEmpty()) {
            return "平台暂时没有可推荐的商家";
        }
        return matched.stream().map(this::describe).collect(Collectors.joining("\n"));
    }

    private List<Merchant> matchMerchants(String keyword, int limit) {
        String normalized = normalize(keyword);
        List<Merchant> merchants = merchantService.list(null);
        if (normalized.isBlank()) {
            return merchants.stream().limit(limit).toList();
        }
        return merchants.stream()
                .filter(merchant -> containsNormalized(merchant.getName(), normalized)
                        || containsNormalized(merchant.getCategory(), normalized)
                        || containsNormalized(merchant.getDescription(), normalized)
                        || normalized.contains(normalize(merchant.getName()))
                        || normalized.contains(normalize(merchant.getCategory())))
                .limit(limit)
                .toList();
    }

    private static boolean containsNormalized(String value, String keyword) {
        return value != null && normalize(value).contains(keyword);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private String describe(Merchant merchant) {
        return "商家=" + merchant.getName()
                + "; 分类=" + merchant.getCategory()
                + "; 地址=" + merchant.getAddress()
                + "; 电话=" + merchant.getPhone()
                + "; 营业时间=" + merchant.getOpenHours()
                + "; 优惠=" + merchant.getPromotion()
                + "; 介绍=" + merchant.getDescription();
    }

    private String describeVoucher(SeckillVoucher voucher) {
        LocalDateTime now = LocalDateTime.now();
        String state;
        if (now.isBefore(voucher.getBeginTime())) {
            state = "未开始";
        } else if (now.isAfter(voucher.getEndTime())) {
            state = "已结束";
        } else if (voucher.getStock() <= 0) {
            state = "数据库库存已售罄";
        } else {
            state = "进行中";
        }
        return "- 券ID=" + voucher.getId()
                + "; 标题=" + voucher.getTitle()
                + "; 秒杀价=" + voucher.getPrice() + "元"
                + "; 数据库库存=" + voucher.getStock()
                + "; 状态=" + state
                + "; 开始=" + voucher.getBeginTime()
                + "; 结束=" + voucher.getEndTime();
    }
}
