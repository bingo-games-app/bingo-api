package com.bingo.games.app.bingo.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class JwtAuthenticationIntegrationTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private JwtTokenService jwtTokens;
    @Autowired
    private JwtEncoder jwtEncoder;
    @Autowired
    private GuestTokenService guestTokens;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void authenticatedOwnerCanCreateGame() throws Exception {
        UUID ownerId = createOwner();
        String token = jwtTokens.issue(ownerId).token();

        mockMvc.perform(post("/api/games")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("""
                                {"name":"Bingo Teste","mode":"AUTOMATIC"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(ownerId.toString()));
    }

    @Test
    void authenticatedGuestCannotCreateGame() throws Exception {
        UUID ownerId = createOwner();
        UUID gameId = UUID.randomUUID();
        String joinCode = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        jdbc.sql("""
                        INSERT INTO game (id, name, owner_id, join_code, mode)
                        VALUES (:id, 'Guest test game', :owner, :code, 'MANUAL')
                        """)
                .param("id", gameId)
                .param("owner", ownerId)
                .param("code", joinCode)
                .update();
        String guestToken = guestTokens.newToken();
        jdbc.sql("""
                        INSERT INTO participant (game_id, name, guest_token_hash)
                        VALUES (:game, 'Guest', :hash)
                        """)
                .param("game", gameId)
                .param("hash", guestTokens.hash(guestToken))
                .update();

        mockMvc.perform(post("/api/games")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType("application/json")
                        .content("""
                                {"name":"Bingo Teste","mode":"AUTOMATIC"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void requestWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType("application/json")
                        .content("""
                                {"name":"Bingo Teste","mode":"AUTOMATIC"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void jwtWithTamperedSignatureReturns401() throws Exception {
        String validToken = jwtTokens.issue(UUID.randomUUID()).token();
        String[] parts = validToken.split("\\.");
        String changedSignature = (parts[2].charAt(0) == 'A' ? "B" : "A") + parts[2].substring(1);
        String tamperedToken = parts[0] + "." + parts[1] + "." + changedSignature;

        mockMvc.perform(post("/api/games")
                        .header("Authorization", "Bearer " + tamperedToken)
                        .contentType("application/json")
                        .content("""
                                {"name":"Bingo Teste","mode":"AUTOMATIC"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void expiredJwtReturns401() throws Exception {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtTokenService.ISSUER)
                .subject(UUID.randomUUID().toString())
                .issuedAt(now.minusSeconds(1200))
                .expiresAt(now.minusSeconds(600))
                .claim("token_use", "access")
                .build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims)).getTokenValue();

        mockMvc.perform(post("/api/games")
                        .header("Authorization", "Bearer " + expiredToken)
                        .contentType("application/json")
                        .content("""
                                {"name":"Bingo Teste","mode":"AUTOMATIC"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private UUID createOwner() {
        UUID ownerId = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO app_user (id, name, email, password_hash)
                        VALUES (:id, 'Owner', :email, 'integration-test-hash')
                        """)
                .param("id", ownerId)
                .param("email", ownerId + "@jwt-test.example")
                .update();
        return ownerId;
    }
}
