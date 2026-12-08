# Example: Spring Boot MVC

## Setup and Run
```
$ mvn spring-boot:run 
```

```
$ mvn clean package
$ java -jar target/springboot-mvc-0.0.1-SNAPSHOT.jar
```

## Access the Web Application
```
URL: https://localhost:8443/index.html

$ curl -i -k https://localhost:8443/index.html
$ curl -i -k -X POST -d 'word=cat&language=Deutsch&action=Translate' https://localhost:8443/translator
```

## Spring MVC

The term Spring MVC is used for many things:

* Implementing the **Model-View-Controller pattern** in a Spring application.

* Creating an application specifically using Spring MVC component concepts like the **Model interface**, 
  **@Controller classes**, and **view technologies**.

Spring MVC can be considered both an approach and an implementation.

### View Technologies
**Template engines** provide a way for a so-called server-side application to generate the final pages that 
will be displayed and executed in the end user’s browser. 
These view technologies differ in approaches but generally provide the following:
* A **template language** and/or collection of tags that define inputs used by the template engine to produce the expected outcome
* A **view resolver** that determines the view/template to use to fulfill a requested resource.

**Thymeleaf** is perhaps the most widely used of these for several reasons and provides excellent support for 
both Spring MVC and Spring WebFlux applications. 

Thymeleaf uses **natural templates**: files that incorporate code elements but that can be opened and viewed directly 
(and correctly) in any standard web browser.

**Plain HTML pages** requires no template support.
By default, a Spring Boot application will look for static pages in the classpath under **static and public directories**. 
To properly place them there during build, place them within one of those two directories under **src/main/resources** 
within the project.


### Model and Controller
In Spring’s approach to building web sites, HTTP requests are handled by a controller. 
You can easily identify the controller by the **@Controller** annotation.

_Example_: Controller class
```Java
@Controller
public class TranslatorController
{
    @Autowired
    private TranslatorService service;

    @PostMapping("/translator")
    public String translate(@RequestParam(name="language") String language, 
                            @RequestParam(name="word") String word, 
                            Model model)
    {
        String translation = service.translate(word);
        model.addAttribute("word", word);
        model.addAttribute("translation", translation);
        return "translation";
    }
}
```

Within an controler class, each method annotated with **@RequestMapping** or one of its specialized aliases like 
**@PostMapping** will return a String value that corresponds to the name of a template file minus its extension.

**@RequestParam** binds the value of the HTTP query string parameter name into the name parameter of a controller 
method.

Application data can be added to a **Model** object, to making it accessible to the view template.


## Styling

Both pages share one stylesheet with a light, minimal design: a white
card on an off-white background, a serif heading, and dark navy as the
only accent color.

| Input page (`index.html`)        | Result page (`translation.html`)          |
|----------------------------------|-------------------------------------------|
| ![Input page](figures/index.png) | ![Result page](figures/translation.png)   |

### Static Resources

The stylesheet is a **static resource**, like `index.html`:

```
src/main/resources/
    static/
        index.html          => https://localhost:8443/index.html
        css/style.css       => https://localhost:8443/css/style.css
    templates/
        translation.html    => rendered by Thymeleaf
```

Spring Boot serves every file below `static/` directly, without any
controller.

### Linking the Stylesheet

The **plain HTML page** uses a relative link:

```html
<link rel="stylesheet" href="css/style.css">
```

The **Thymeleaf template** uses two attributes:

```html
<link rel="stylesheet" href="../static/css/style.css"
      th:href="@{/css/style.css}">
```

* `th:href="@{/css/style.css}"` is evaluated by Thymeleaf and creates a
    URL relative to the application's context path. The result is
    `href="/css/style.css"`.

* `href="../static/css/style.css"` is only used when the template file
    is opened directly in a browser. This is how **natural templates**
    work: the page also looks right without a running server.

The same applies to the sample values in the template:

```html
<dl class="result">
    <dt>Word</dt>
    <dd class="word" th:text="${word}">cat</dd>
    <dt>Translation</dt>
    <dd class="translation" th:text="${translation}">Katze</dd>
</dl>
```

Thymeleaf replaces `cat` and `Katze` with the model attributes `word`
and `translation`.


## Resources
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)

* [Spring RequestMapping](https://www.baeldung.com/spring-requestmapping)

* Mark Heckler. **Spring Boot: Up and Running**. O'Reilly Media, 2021

*Egon Teiniker, 2017-2025, GPL v3.0*
