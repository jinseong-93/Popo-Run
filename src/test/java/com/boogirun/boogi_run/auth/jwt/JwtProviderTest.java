package com.boogirun.boogi_run.auth.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtProviderTest {

    private static final String SECRET = "test-secret-key-test-secret-key-test-secret-key";

    private final JwtProvider jwtProvider = new JwtProvider(SECRET, 3_600_000L);

    @Test
    void 발급한_토큰에서_userId를_복원한다() {
        String token = jwtProvider.createToken(42L);

        assertEquals(42L, jwtProvider.parseUserId(token));
    }

    @Test
    void 만료된_토큰은_거부한다() {
        JwtProvider expiredProvider = new JwtProvider(SECRET, -1000L);
        String token = expiredProvider.createToken(42L);

        assertThrows(ExpiredJwtException.class, () -> jwtProvider.parseUserId(token));
    }

    @Test
    void 다른_키로_서명된_토큰은_거부한다() {
        JwtProvider otherProvider = new JwtProvider("other-secret-key-other-secret-key-other-key", 3_600_000L);
        String token = otherProvider.createToken(42L);

        assertThrows(JwtException.class, () -> jwtProvider.parseUserId(token));
    }
}
