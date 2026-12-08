package org.se.lab;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class ClientConfig
{
    // The injected RestClient.Builder is already configured with the
    // SSL bundle "client" (spring.http.client.ssl.bundle=client).
    // Alternatively, per client: builder.apply(ssl.fromBundle("client"))
    @Bean
    public RestClient articleRestClient(RestClient.Builder builder,
                                        @Value("${article-service.url}") String url)
    {
        return builder
                .baseUrl(url)
                .build();
    }

    // Creates the implementation of the ArticleClient interface
    @Bean
    public ArticleClient articleClient(RestClient articleRestClient)
    {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(articleRestClient))
                .build();
        return factory.createClient(ArticleClient.class);
    }
}
