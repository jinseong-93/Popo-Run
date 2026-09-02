package com.poporun.popo_run.apilog.service;

import com.poporun.popo_run.apilog.entity.ApiEndpoint;
import com.poporun.popo_run.apilog.repository.ApiEndpointRepository;
import io.swagger.v3.oas.annotations.Operation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiEndpointCatalogInitializerTest {

    @Mock
    private RequestMappingHandlerMapping handlerMapping;
    @Mock
    private ApiEndpointRepository apiEndpointRepository;
    @Mock
    private ApplicationReadyEvent readyEvent;
    @Mock
    private ConfigurableApplicationContext appContext;

    private final ApiEndpointCatalog catalog = new ApiEndpointCatalog();
    private ApiEndpointCatalogInitializer initializer;

    private final List<ApiEndpoint> stored = new ArrayList<>();

    static class SampleController {
        @Operation(summary = "러닝 기록 저장")
        public void createRun() {}

        @Operation(summary = "내 러닝 기록 목록")
        public void getRuns() {}

        public void noOperation() {}

        @Operation(summary = "내부용", hidden = true)
        public void hidden() {}
    }

    @BeforeEach
    void setUp() throws Exception {
        initializer = new ApiEndpointCatalogInitializer(apiEndpointRepository, catalog);

        lenient().when(readyEvent.getApplicationContext()).thenReturn(appContext);
        lenient().when(appContext.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class))
                .thenReturn(handlerMapping);
        lenient().when(apiEndpointRepository.findByHttpMethodAndPathPattern(anyString(), anyString()))
                .thenReturn(Optional.empty());
        lenient().when(apiEndpointRepository.save(any(ApiEndpoint.class))).thenAnswer(inv -> {
            ApiEndpoint e = inv.getArgument(0);
            stored.add(e);
            return e;
        });
        lenient().when(apiEndpointRepository.findAll()).thenReturn(stored);
    }

    private HandlerMethod handler(String method) throws NoSuchMethodException {
        Method m = SampleController.class.getMethod(method);
        return new HandlerMethod(new SampleController(), m);
    }

    private RequestMappingInfo mapping(String path, RequestMethod verb) {
        return RequestMappingInfo.paths(path).methods(verb).build();
    }

    @Test
    void Operation_summary를_설명으로_카탈로그와_테이블에_넣는다() throws Exception {
        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        handlers.put(mapping("/runs", RequestMethod.POST), handler("createRun"));
        handlers.put(mapping("/runs", RequestMethod.GET), handler("getRuns"));
        when(handlerMapping.getHandlerMethods()).thenReturn(handlers);

        initializer.rebuild(readyEvent);

        assertEquals("러닝 기록 저장", catalog.describe("POST", "/runs"));
        assertEquals("내 러닝 기록 목록", catalog.describe("GET", "/runs"));
        verify(apiEndpointRepository).save(argThatMethodPattern("POST", "/runs"));
        verify(apiEndpointRepository).save(argThatMethodPattern("GET", "/runs"));
    }

    @Test
    void Operation이_없으면_설명은_null이고_카탈로그에는_넣지_않는다() throws Exception {
        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        handlers.put(mapping("/ping", RequestMethod.GET), handler("noOperation"));
        when(handlerMapping.getHandlerMethods()).thenReturn(handlers);

        initializer.rebuild(readyEvent);

        assertNull(catalog.describe("GET", "/ping"));
        assertEquals(1, stored.size());
        assertNull(stored.get(0).getDescription());
    }

    @Test
    void hidden_처리된_API는_카탈로그에서_제외한다() throws Exception {
        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        handlers.put(mapping("/secret", RequestMethod.GET), handler("hidden"));
        when(handlerMapping.getHandlerMethods()).thenReturn(handlers);

        initializer.rebuild(readyEvent);

        assertNull(catalog.describe("GET", "/secret"));
        assertTrue(stored.isEmpty());
    }

    @Test
    void 이번_기동에_없는_엔드포인트_행은_지운다() throws Exception {
        ApiEndpoint stale = new ApiEndpoint("DELETE", "/legacy", "옛날 API");
        stored.add(stale);

        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        handlers.put(mapping("/runs", RequestMethod.POST), handler("createRun"));
        when(handlerMapping.getHandlerMethods()).thenReturn(handlers);

        initializer.rebuild(readyEvent);

        verify(apiEndpointRepository).delete(stale);
    }

    private static ApiEndpoint argThatMethodPattern(String method, String pattern) {
        return org.mockito.ArgumentMatchers.argThat(e ->
                e != null && method.equals(e.getHttpMethod()) && pattern.equals(e.getPathPattern()));
    }
}
