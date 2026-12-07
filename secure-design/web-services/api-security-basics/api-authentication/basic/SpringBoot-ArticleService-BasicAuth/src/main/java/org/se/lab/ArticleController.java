package org.se.lab;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/articles")
public class ArticleController
{
    @Autowired
    private ArticleRepository repository;

    @GetMapping
    ResponseEntity<?> findAll()
    {
        return ResponseEntity.ok(repository.findAll());
    }

    @GetMapping("/{id}")
    ResponseEntity<Article> findById(@PathVariable Long id)
    {
        Optional<Article> optionalArticle = repository.findById(id);
        if(optionalArticle.isPresent())
        {
            return ResponseEntity.ok(optionalArticle.get());
        }
        else
        {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Article insert(@RequestBody Article article)
    {
        article.setId(null);
        return repository.save(article);
    }


    @PutMapping("/{id}")
    public ResponseEntity<Article> update(@PathVariable Long id, @RequestBody Article newArticle)
    {
        Optional<Article> optionalArticle = repository.findById(id);
        if(optionalArticle.isPresent())
        {
            Article article = optionalArticle.get();
            article.setDescription(newArticle.getDescription());
            article.setPrice(newArticle.getPrice());
            repository.save(article);
            return ResponseEntity.ok(article);
        }
        else
        {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id)
    {
        if(repository.existsById(id))
        {
            repository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        else
        {
            return ResponseEntity.notFound().build();
        }
    }
}
