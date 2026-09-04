package com.poporun.popo_run.notification.push;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.notification.entity.NotificationType;
import com.poporun.popo_run.user.entity.DeviceOs;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 카카오 /v2/push/send는 application/x-www-form-urlencoded만 받는다 (JSON이면 code -2).
// 실제로 나가는 Content-Type과 폼 필드를 로컬 HTTP 서버로 붙잡아 검증한다.
class KakaoPushClientTest {

    private HttpServer server;
    private final AtomicReference<String> receivedContentType = new AtomicReference<>();
    private final AtomicReference<String> receivedBody = new AtomicReference<>();
    private int responseStatus = 200;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v2/push/send", exchange -> {
            receivedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(responseStatus, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private KakaoPushClient client() {
        return client("test-admin-key", "", "sandbox");
    }

    private KakaoPushClient client(String adminKey, String returnUrl) {
        return client(adminKey, returnUrl, "sandbox");
    }

    private KakaoPushClient client(String adminKey, String returnUrl, String apnsEnv) {
        String baseUrl = "http://localhost:" + server.getAddress().getPort();
        return new KakaoPushClient(RestClient.builder(), new ObjectMapper(), baseUrl, adminKey, returnUrl, apnsEnv);
    }

    private PushContent content() {
        return new PushContent("새 이벤트가 등록되었습니다", "10월 마라톤 대회", NotificationType.EVENT, 14L);
    }

    @Test
    void form_urlencoded로_bypass_uuids_push_message를_보낸다() {
        client().send(26L, "push-token-abc", DeviceOs.IOS, content());

        assertTrue(receivedContentType.get().startsWith("application/x-www-form-urlencoded"),
                "Content-Type: " + receivedContentType.get());

        String body = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertTrue(body.contains("bypass=true"), body);
        assertTrue(body.contains("uuids=[\"26\"]"), body);
        assertTrue(body.contains("push_message="), body);
        assertTrue(body.contains("\"push_token\":\"push-token-abc\""), body);
        assertTrue(body.contains("\"for_apns\""), body);
        assertTrue(body.contains("\"apns_env\":\"sandbox\""), body);
    }

    @Test
    void apns_env는_설정값을_따른다() {
        client("test-admin-key", "", "production")
                .send(26L, "push-token", DeviceOs.IOS, content());

        String body = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertTrue(body.contains("\"apns_env\":\"production\""), body);
    }

    @Test
    void 안드로이드에는_apns_env를_담지_않는다() {
        client().send(26L, "fcm-token", DeviceOs.ANDROID, content());

        String body = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertTrue(!body.contains("apns_env"), body);
    }

    @Test
    void 안드로이드는_for_fcm_notification을_담는다() {
        client().send(26L, "fcm-token", DeviceOs.ANDROID, content());

        String body = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertTrue(body.contains("\"for_fcm\""), body);
        assertTrue(body.contains("\"notification\":{"), body);
    }

    @Test
    void return_url이_설정되면_push_message에_담는다() {
        client("test-admin-key", "https://popo-run.ddns.net/push/kakao/feedback")
                .send(26L, "push-token", DeviceOs.IOS, content());

        String body = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertTrue(body.contains("\"return_url\":\"https://popo-run.ddns.net/push/kakao/feedback\""), body);
    }

    @Test
    void return_url이_비어있으면_담지_않는다() {
        client().send(26L, "push-token", DeviceOs.IOS, content());

        String body = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertTrue(!body.contains("return_url"), body);
    }

    @Test
    void 카카오가_4xx면_BusinessException을_던진다() {
        responseStatus = 400;

        assertThrows(BusinessException.class,
                () -> client().send(26L, "push-token", DeviceOs.ANDROID, content()));
    }

    @Test
    void 어드민_키가_비어있으면_호출하지_않는다() {
        client("", "").send(26L, "push-token", DeviceOs.IOS, content());

        assertEquals(null, receivedBody.get());
    }
}
