package com.poporun.popo_run.auth.jwt;

import com.poporun.popo_run.user.entity.UserRole;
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
        String token = jwtProvider.createToken(42L, UserRole.USER);

        assertEquals("42", jwtProvider.parseClaims(token).getSubject());
    }

    @Test
    void 발급한_토큰에_role_클레임이_담긴다() {
        String token = jwtProvider.createToken(42L, UserRole.ADMIN);

        assertEquals("ADMIN",
                jwtProvider.parseClaims(token).get(JwtProvider.ROLE_CLAIM, String.class));
    }

    @Test
    void 만료된_토큰은_거부한다() {
        JwtProvider expiredProvider = new JwtProvider(SECRET, -1000L);
        String token = expiredProvider.createToken(42L, UserRole.USER);

        assertThrows(ExpiredJwtException.class, () -> jwtProvider.parseClaims(token));
    }

    @Test
    void 다른_키로_서명된_토큰은_거부한다() {
        JwtProvider otherProvider = new JwtProvider("other-secret-key-other-secret-key-other-key", 3_600_000L);
        String token = otherProvider.createToken(42L, UserRole.USER);

        assertThrows(JwtException.class, () -> jwtProvider.parseClaims(token));
    }
}
