package com.poporun.popo_run.notification.push;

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
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 카카오 /v2/push/send는 Content-Type이 정확히 "application/json"이어야 한다
// (charset이 붙으면 400 code -2). 실제로 나가는 헤더를 로컬 HTTP 서버로 붙잡아 검증한다.
class KakaoPushClientTest {

    private HttpServer server;
    private final AtomicReference<String> receivedContentType = new AtomicReference<>();
    private int responseStatus = 200;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v2/push/send", exchange -> {
            receivedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            exchange.getRequestBody().readAllBytes();
            byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(responseStatus, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private KakaoPushClient client() {
        String baseUrl = "http://localhost:" + server.getAddress().getPort();
        return new KakaoPushClient(RestClient.builder(), baseUrl, "test-admin-key");
    }

    private PushContent content() {
        return new PushContent("제목", "본문", NotificationType.EVENT, 14L);
    }

    @Test
    void 요청_Content_Type에_charset이_붙지_않는다() {
        client().send(1L, "push-token", DeviceOs.IOS, content());

        assertEquals("application/json", receivedContentType.get());
    }

    @Test
    void 카카오가_4xx면_BusinessException을_던진다() {
        responseStatus = 400;

        assertThrows(BusinessException.class,
                () -> client().send(1L, "push-token", DeviceOs.ANDROID, content()));
    }
}
