package org.se.lab;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Application
{
    static
    {
        // The server certificate (CN=se) does not match "localhost".
        // Disable host verification - compare with: curl -k
        // Better: create the server certificate with -ext SAN=dns:localhost
        System.setProperty("jdk.internal.httpclient.disableHostnameVerification", "true");
    }

    public static void main(String[] args)
    {
        SpringApplication.run(Application.class, args);
    }

    // Demo: list all articles when the application starts
    @Bean
    CommandLineRunner listArticles(ArticleClient client)
    {
        return args -> client.findAll()
                .forEach(article -> System.out.println(">> " + article));
    }
}
