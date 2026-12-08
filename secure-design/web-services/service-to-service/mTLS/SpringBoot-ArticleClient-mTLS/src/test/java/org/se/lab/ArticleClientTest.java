package org.se.lab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import java.net.http.HttpClient;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Requires a running SpringBoot-ArticleService-mTLS on port 8443
@SpringBootTest(properties = "spring.main.web-application-type=none")
class ArticleClientTest
{
    static
    {
        // Disable host verification - compare with: curl -k
        System.setProperty("jdk.internal.httpclient.disableHostnameVerification", "true");
    }

    @Autowired
    private ArticleClient client;

    @Autowired
    private SslBundles sslBundles;


    // curl -k --key privkey.pem --cert client.crt https://localhost:8443/articles/1
    @Test
    void testFindById()
    {
        Article article = client.findById(1L);

        assertEquals(new Article(1L, "Design Patterns", 4295), article);
    }

    // curl -k --key privkey.pem --cert client.crt https://localhost:8443/articles/666
    @Test
    void testFindById_NotFound()
    {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> client.findById(666L));
    }

    // curl -k --key privkey.pem --cert client.crt https://localhost:8443/articles
    @Test
    void testFindAll()
    {
        List<Article> articles = client.findAll();

        assertFalse(articles.isEmpty());
    }

    // curl -k --key privkey.pem --cert client.crt -X POST https://localhost:8443/articles ...
    @Test
    void testInsert()
    {
        Article article = client.insert(
                new Article(null, "Microservices Patterns: With examples in Java", 2550));

        assertNotNull(article.id());
        assertEquals(2550, article.price());
    }

    // curl -k --key privkey.pem --cert client.crt -X PUT https://localhost:8443/articles/2 ...
    @Test
    void testUpdate()
    {
        Article article = client.update(2L, new Article(null, "Effective Java", 9999));

        assertEquals(new Article(2L, "Effective Java", 9999), article);
    }


    // curl -k https://localhost:8443/articles
    @Test
    void testWithoutClientCertificate()
    {
        // TLS only: trust the server (truststore of the SSL bundle),
        // but send no client certificate.
        SSLContext noClientCert = trustOnly();

        ClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().sslContext(noClientCert).build());
        RestClient restClient = RestClient.builder()
                .baseUrl("https://localhost:8443")
                .requestFactory(factory)
                .build();

        ResourceAccessException e = assertThrows(ResourceAccessException.class,
                () -> restClient.get().uri("/articles").retrieve().body(String.class));
        // The server aborts the TLS handshake (alert: certificate required)
        assertInstanceOf(SSLHandshakeException.class, e.getCause());
        System.out.println("Expected: " + e.getCause());
    }

    private SSLContext trustOnly()
    {
        try
        {
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null,      // no key managers => no client certificate
                    sslBundles.getBundle("client").getManagers().getTrustManagers(),
                    null);
            return ctx;
        }
        catch(Exception e)
        {
            throw new IllegalStateException(e);
        }
    }
}
