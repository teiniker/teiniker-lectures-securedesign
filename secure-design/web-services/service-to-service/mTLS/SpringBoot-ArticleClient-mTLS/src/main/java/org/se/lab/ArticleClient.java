package org.se.lab;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.service.annotation.PutExchange;

import java.util.List;

// Declarative HTTP interface: Spring generates the implementation.
// No HTTP or TLS code is needed in the callers.
@HttpExchange(url = "/articles", accept = "application/json")
public interface ArticleClient
{
    @GetExchange
    List<Article> findAll();

    @GetExchange("/{id}")
    Article findById(@PathVariable Long id);

    @PostExchange
    Article insert(@RequestBody Article article);

    @PutExchange("/{id}")
    Article update(@PathVariable Long id, @RequestBody Article article);

    @DeleteExchange("/{id}")
    ResponseEntity<Void> delete(@PathVariable Long id);
}
