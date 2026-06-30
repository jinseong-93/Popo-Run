package com.boogirun.boogi_run.weather.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.weather.dto.KmaResponse;
import com.boogirun.boogi_run.weather.dto.KmaResponse.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 기상청 단기예보 호출 — 격자(nx,ny)의 현재 날씨(초단기실황 + 하늘상태)
@Slf4j
@Component
public class KmaApiClient {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public KmaApiClient(
            RestClient.Builder builder,
            @Value("${kma.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = builder.requestFactory(factory).build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    // 격자의 현재 날씨를 category→value 맵으로 반환 (T1H,PTY,REH,WSD,VEC,RN1 + SKY)
    public Map<String, String> getWeather(int nx, int ny) {
        Map<String, String> result = new HashMap<>();
        // 초단기실황: 관측값
        for (Item it : ultraSrtNcst(nx, ny)) {
            if (it.category() != null && it.obsrValue() != null) {
                result.put(it.category(), it.obsrValue());
            }
        }
        // 초단기예보: 하늘상태(SKY)는 실황에 없으므로 예보의 가장 가까운 시각 값 사용.
        // SKY는 보조 정보라 실패해도 실황 날씨는 그대로 반환 (격자 전체 실패 방지)
        try {
            for (Item it : ultraSrtFcst(nx, ny)) {
                if ("SKY".equals(it.category())) {
                    result.put("SKY", it.fcstValue());
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("기상청 하늘상태(SKY) 조회 실패 (격자 {},{}) — 실황만 사용", nx, ny);
        }
        return result;
    }

    private List<Item> ultraSrtNcst(int nx, int ny) {
        LocalDateTime base = LocalDateTime.now(KST);
        if (base.getMinute() < 15) { // 매시 10분 이후 제공 → 여유 두고 이전 정시
            base = base.minusHours(1);
        }
        String url = baseUrl + "/getUltraSrtNcst?" + common()
                + "&base_date=" + base.format(YMD)
                + "&base_time=" + String.format("%02d00", base.getHour())
                + "&nx=" + nx + "&ny=" + ny;
        return call(url);
    }

    private List<Item> ultraSrtFcst(int nx, int ny) {
        LocalDateTime base = LocalDateTime.now(KST);
        if (base.getMinute() < 50) { // 매시 45분 이후 제공 → 여유 두고 이전 시각 30분 발표
            base = base.minusHours(1);
        }
        String url = baseUrl + "/getUltraSrtFcst?" + common()
                + "&base_date=" + base.format(YMD)
                + "&base_time=" + String.format("%02d30", base.getHour())
                + "&nx=" + nx + "&ny=" + ny;
        return call(url);
    }

    private String common() {
        // serviceKey는 이미 URL 인코딩된 값이라 URI.create로 추가 인코딩을 막는다
        return "serviceKey=" + serviceKey + "&dataType=JSON&numOfRows=100&pageNo=1";
    }

    private List<Item> call(String url) {
        try {
            KmaResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(KmaResponse.class);
            if (response == null || !response.isSuccess()) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
            }
            return response.items();
        } catch (RestClientException e) {
            // url에는 serviceKey가 포함되므로 로그에 남기지 않는다
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
