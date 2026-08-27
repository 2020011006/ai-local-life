package com.example.locallife;

import com.example.locallife.mapper.VoucherOrderMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LocalLifeIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private VoucherOrderMapper orderMapper;

    @Test
    void webExperienceIsServedFromTheApplication() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("邻里集 · AI 本地生活")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"chatPanel\"")));

        mockMvc.perform(get("/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("pollOrder")));

        mockMvc.perform(get("/styles.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(".voucher-row")));

        mockMvc.perform(get("/admin/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/admin/index.html"));

        mockMvc.perform(get("/admin/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"merchantForm\"")));

        mockMvc.perform(get("/admin/admin.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("X-Admin-Key")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/api/v1/merchants")));

        mockMvc.perform(get("/missing-front-end-asset.js"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void merchantQueryAndCacheInvalidationWorkEndToEnd() throws Exception {
        mockMvc.perform(get("/api/v1/merchants/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("云巷咖啡"));

        String update = """
                {
                  "name": "云巷咖啡",
                  "category": "咖啡甜品",
                  "address": "上海市静安区愚园路108号",
                  "phone": "021-55550001",
                  "description": "安静的社区咖啡馆",
                  "promotion": "测试专享：第二杯半价",
                  "openHours": "08:00-22:00"
                }
                """;
        mockMvc.perform(put("/api/v1/merchants/1")
                        .header("X-Admin-Key", "local-life-admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .content(update.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/merchants/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.promotion").value("测试专享：第二杯半价"));
    }

    @Test
    void merchantCanBeCreatedAndImmediatelyQueriedByAi() throws Exception {
        String request = """
                {
                  "name": "青禾书屋",
                  "category": "书店阅读",
                  "address": "上海市静安区常德路27号",
                  "phone": "021-55550027",
                  "description": "提供咖啡与社区阅读空间",
                  "promotion": "新客到店赠送书签",
                  "openHours": "09:00-21:00"
                }
                """;

        String response = mockMvc.perform(post("/api/v1/merchants")
                        .header("X-Admin-Key", "local-life-admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .content(request.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("青禾书屋"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        long merchantId = objectMapper.readTree(response).path("data").path("id").asLong();
        mockMvc.perform(get("/api/v1/merchants/{id}", merchantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.address").value("上海市静安区常德路27号"));

        String chat = """
                {"conversationId":"new-merchant-chat","message":"青禾书屋在哪里？"}
                """;
        mockMvc.perform(post("/api/v1/chat")
                        .header("X-User-Id", 770027L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .content(chat.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.answer").value(org.hamcrest.Matchers.containsString("常德路27号")));
    }

    @Test
    void merchantWriteRequiresAdminKey() throws Exception {
        String request = """
                {"name":"未授权商家","category":"测试","address":"测试地址"}
                """;
        mockMvc.perform(post("/api/v1/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ADMIN_UNAUTHORIZED"));
    }

    @Test
    void seckillIsQueuedAndPersistedAsynchronouslyWithOneOrderPerUser() throws Exception {
        long userId = 880001L;
        String response = mockMvc.perform(post("/api/v1/vouchers/1001/seckill")
                        .header("X-User-Id", userId))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("QUEUED"))
                .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        long orderId = json.path("data").path("orderId").asLong();
        assertThat(orderId).isPositive();

        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(orderMapper.selectById(orderId)).isNotNull());

        mockMvc.perform(get("/api/v1/orders/{id}", orderId)
                        .header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CREATED"));

        mockMvc.perform(post("/api/v1/vouchers/1001/seckill")
                        .header("X-User-Id", userId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_ORDER"));
    }

    @Test
    void localCustomerServiceMaintainsMultiTurnMerchantContext() throws Exception {
        String first = """
                {"conversationId":"integration-chat","message":"云巷咖啡有什么优惠？"}
                """;
        mockMvc.perform(post("/api/v1/chat")
                        .header("X-User-Id", 770001L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .content(first.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.answer").value(org.hamcrest.Matchers.containsString("优惠")));

        String followUp = """
                {"conversationId":"integration-chat","message":"它几点关门？"}
                """;
        mockMvc.perform(post("/api/v1/chat")
                        .header("X-User-Id", 770001L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .content(followUp.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.answer").value(org.hamcrest.Matchers.containsString("22:00")));
    }

    @Test
    void bloomFilterRejectsObviouslyMissingMerchant() throws Exception {
        mockMvc.perform(get("/api/v1/merchants/99999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MERCHANT_NOT_FOUND"));
    }
}
