package com.boogirun.boogi_run.facility.dto;

import com.boogirun.boogi_run.facility.entity.Restroom;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestroomApiResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 실제 응답 구조 (경도 필드는 문서의 lng가 아니라 lon으로 내려옴)
    private static final String JSON = """
            {"response":{"header":{"resultMsg":"NORMAL_CODE","resultCode":"00"},
            "body":{"totalCount":"1","items":{"item":[
            {"name":"수변공원 제1공중화장실","gbn":"공중화장실",
            "addr_r":"부산광역시 수영구 민락수변로 95","addr_j":"부산광역시 수영구 민락동 110-27",
            "both_sexes":"N","tel_no":"051-610-4445","open_time":"24시","alarm_bell":"여자",
            "course":"2","gugan":"2","lat":"35.1547365399999","lon":"129.1310683"}
            ]},"pageNo":"1","numOfRows":"1"}}}
            """;

    @Test
    void 응답을_파싱하고_화장실_엔티티로_매핑한다() throws Exception {
        RestroomApiResponse response = objectMapper.readValue(JSON, RestroomApiResponse.class);

        assertTrue(response.isSuccess());
        assertEquals(1, response.items().size());

        Restroom r = Restroom.from(response.items().get(0));
        assertEquals("수변공원 제1공중화장실", r.getName());
        assertEquals("공중화장실", r.getType());
        assertFalse(r.isUnisex());            // both_sexes = N
        assertEquals("2-2", r.getSectionId()); // course-gugan
        assertEquals(35.1547365399999, r.getLat());
        assertEquals(129.1310683, r.getLng()); // lon 필드가 경도로 매핑되는지 (0이면 매핑 실패)
    }
}
