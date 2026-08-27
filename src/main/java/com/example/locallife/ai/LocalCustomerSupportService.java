package com.example.locallife.ai;

import com.example.locallife.domain.Merchant;
import com.example.locallife.service.MerchantService;
import com.example.locallife.service.VoucherService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@Profile("!prod")
public class LocalCustomerSupportService implements CustomerSupportService {
    private final MerchantService merchantService;
    private final VoucherService voucherService;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public LocalCustomerSupportService(MerchantService merchantService, VoucherService voucherService) {
        this.merchantService = merchantService;
        this.voucherService = voucherService;
    }

    @Override
    public ChatReply chat(String conversationId, Long userId, String message) {
        Session session = sessions.computeIfAbsent(key(conversationId, userId), ignored -> new Session());
        List<Merchant> merchants = merchantService.list(null);
        Merchant mentioned = merchants.stream()
                .filter(merchant -> message.contains(merchant.getName()))
                .findFirst()
                .orElse(null);
        if (mentioned != null) {
            session.merchantId = mentioned.getId();
        }

        String answer;
        Merchant context = session.merchantId == null ? null : merchantService.get(session.merchantId);
        if (containsAny(message, "有哪些商家", "商家列表", "推荐商家", "有什么店")) {
            answer = "目前可查询的商家有：" + merchants.stream()
                    .map(merchant -> merchant.getName() + "（" + merchant.getCategory() + "）")
                    .collect(Collectors.joining("、")) + "。你可以继续问某家店的地址、营业时间或优惠。";
        } else if (context == null) {
            answer = "请告诉我想了解的商家名称，例如“云巷咖啡有什么优惠”。";
        } else if (containsAny(message, "优惠", "活动", "便宜", "折扣")) {
            String voucherSummary = voucherService.list(context.getId()).stream()
                    .map(voucher -> voucher.getTitle() + "（¥" + voucher.getPrice() + "，库存 " + voucher.getStock() + "）")
                    .collect(Collectors.joining("、"));
            answer = context.getName() + "店内优惠：" + safe(context.getPromotion(), "暂无公开优惠")
                    + (voucherSummary.isBlank() ? "；当前没有秒杀券。" : "；秒杀券：" + voucherSummary + "。库存以提交时为准。");
        } else if (containsAny(message, "几点", "营业", "开门", "关门", "时间")) {
            answer = context.getName() + "的营业时间是 " + safe(context.getOpenHours(), "暂未公布") + "。";
        } else if (containsAny(message, "地址", "在哪", "位置", "怎么去")) {
            answer = context.getName() + "位于" + context.getAddress() + "。";
        } else if (containsAny(message, "电话", "联系", "预约")) {
            answer = context.getName() + "的联系电话是 " + safe(context.getPhone(), "暂未公布") + "。";
        } else {
            answer = context.getName() + "：" + safe(context.getDescription(), "暂无更多介绍")
                    + " 地址：" + context.getAddress() + "；营业时间：" + safe(context.getOpenHours(), "暂未公布") + "。";
        }
        return new ChatReply(conversationId, answer, "local-rule-engine", "in-memory");
    }

    @Override
    public void clear(String conversationId, Long userId) {
        sessions.remove(key(conversationId, userId));
    }

    private static boolean containsAny(String message, String... keywords) {
        for (String keyword : keywords) {
            if (message.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String key(String conversationId, Long userId) {
        return userId + ":" + conversationId;
    }

    private static final class Session {
        private Long merchantId;
    }
}
