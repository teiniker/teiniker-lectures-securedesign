package org.se.lab;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookAuthorizationTest
{
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder encoder;


    // Token endpoint

    @Test
    void tokenWithoutCredentials() throws Exception
    {
        mvc.perform(post("/token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWithWrongPassword() throws Exception
    {
        mvc.perform(post("/token").with(httpBasic("student", "wrong")))
                .andExpect(status().isUnauthorized());
    }


    // Authentication: 401 Unauthorized

    @Test
    void infosArePublic() throws Exception
    {
        mvc.perform(get("/infos"))
                .andExpect(status().isOk());
    }

    @Test
    void booksWithoutToken() throws Exception
    {
        mvc.perform(get("/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @Test
    void booksWithBasicAuthentication() throws Exception
    {
        // Username and password are only accepted by the token endpoint
        mvc.perform(get("/books").with(httpBasic("student", "student")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void booksWithTamperedToken() throws Exception
    {
        String token = token("student", "student");
        String tampered = token.substring(0, token.length() - 2)
                + (token.endsWith("AA") ? "BB" : "AA");

        mvc.perform(get("/books").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate",
                        containsString("invalid_token")));
    }

    @Test
    void booksWithExpiredToken() throws Exception
    {
        Instant past = Instant.now().minus(1, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("https://localhost:8443")
                .subject("student")
                .issuedAt(past.minus(10, ChronoUnit.MINUTES))
                .expiresAt(past)
                .claim("scope", "books:read")
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mvc.perform(get("/books").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate",
                        containsString("expired")));
    }


    // Authorization with real tokens

    @Test
    void studentCanReadBooks() throws Exception
    {
        String token = token("student", "student");

        mvc.perform(get("/books").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void studentCannotDeleteBooks() throws Exception
    {
        String token = token("student", "student");
        String id = firstBookId(token);

        mvc.perform(delete("/books/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(header().string("WWW-Authenticate",
                        containsString("insufficient_scope")));
    }

    @Test
    void adminCanDeleteBooks() throws Exception
    {
        String token = token("admin", "admin");
        String id = firstBookId(token);

        mvc.perform(delete("/books/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/books/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }


    // Authorization rules with mocked tokens

    @Test
    void readScopeIsRequired() throws Exception
    {
        mvc.perform(get("/books").with(jwt().authorities()))
                .andExpect(status().isForbidden());
    }

    @Test
    void writeScopeIsRequired() throws Exception
    {
        mvc.perform(delete("/books/42")
                        .with(jwt().authorities(() -> "SCOPE_books:read")))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherRequestsAreDenied() throws Exception
    {
        mvc.perform(post("/books")
                        .with(jwt().authorities(() -> "SCOPE_books:read",
                                () -> "SCOPE_books:write")))
                .andExpect(status().isForbidden());
    }


    // Helper methods

    private String token(String username, String password) throws Exception
    {
        return mvc.perform(post("/token").with(httpBasic(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String firstBookId(String token) throws Exception
    {
        String json = mvc.perform(get("/books").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$[0].id");
    }
}
