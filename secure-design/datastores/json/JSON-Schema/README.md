# JSON Schema

> JSON Schema is a vocabulary that allows you to define the structure, required 
> properties, data types, and other constraints for JSON documents. 
 
We can think of it as a blueprint or contract for your JSON data. 
Here are some key points to understand the concept:

* **Structure Definition:**  
   JSON Schema lets you describe the expected structure of your JSON data. For
   example, you can specify that an object must have properties like `"id"`,
   `"name"`, and `"email"`, and that `"id"` should be an integer, `"name"` a
   string, etc.

* **Validation:**  
   By defining a JSON Schema, you can automatically validate incoming JSON data
   against the schema. This ensures that the data meets the required format and
   constraints before processing it further. Many libraries (like networknt JSON
   Schema Validator or everit-org JSON Schema) can perform this validation.

* **Data Types and Constraints:**  
   You can enforce data types (such as string, number, boolean, object, or
   array) and constraints like minimum/maximum values, string patterns (using
   regular expressions), and allowed enumerations. This helps catch errors early
   by ensuring that the data conforms to expected rules.

* **Documentation and Communication:**  
   JSON Schema serves as a form of documentation for your API or data format. It
   clearly communicates to developers what data is expected, which improves
   collaboration and reduces integration errors.

* **Standardization:**  
   JSON Schema is defined by a formal specification (currently in several
   drafts, like Draft-07 or later). This standardization ensures consistency in
   how schemas are written and interpreted across different tools and platforms.

* **Extensibility:**  
   The schema can include features such as combining schemas (using `allOf`,
   `anyOf`, `oneOf`, etc.), referencing other schemas (`$ref`), and adding
   metadata like titles and descriptions. This makes it a powerful tool not only
   for validation but also for building complex and reusable data definitions.

_Example:_ JSON document representing a book

```json
{
  "id": 1,
  "author": "Joshua Bloch",
  "title": "Effective Java",
  "isbn": "978-0134685991"
}
```

A JSON Schema for this might look like:

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Book",
  "type": "object",
  "properties": {
    "id": { "type": "integer" },
    "author": { "type": "string" },
    "title": { "type": "string" },
    "isbn": { "type": "string" }
  },
  "required": ["id", "author", "title", "isbn"]
}
```

This schema tells us that:
- The JSON document must be an object.
- It must have the properties `"id"`, `"author"`, `"title"`, and `"isbn"`.
- The `"id"` must be an integer, and the others must be strings.
- All listed properties are required.


## JSON Schema and Security

From a security point of view, JSON Schema is a tool for **input
validation**: invalid documents are rejected before the data is processed.
The following sections show what a schema should contain, common pitfalls,
and what JSON Schema cannot do. All examples are tested in
`JSONSecurityTest` (networknt json-schema-validator 1.0.77, Jackson 2.18).

### Restrict Values, Not Just Types

The schema above only checks **types**. A string property accepts any
content and any length, e.g. a 10,000 character title or
`<script>alert('XSS')</script>` as author.

A more secure schema restricts the **values** of all properties
(`book-schema-secure.json`):

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Book",
  "type": "object",
  "additionalProperties": false,
  "properties": {
    "id": {
      "type": "integer",
      "minimum": 1,
      "maximum": 2147483647
    },
    "author": {
      "type": "string",
      "minLength": 1,
      "maxLength": 100,
      "pattern": "^[\\p{L} .'-]+$"
    },
    "title": {
      "type": "string",
      "minLength": 1,
      "maxLength": 200
    },
    "isbn": {
      "type": "string",
      "pattern": "^97[89]-[0-9]{10}$"
    }
  },
  "required": ["id", "author", "title", "isbn"]
}
```

* `additionalProperties: false` rejects unknown properties (e.g. a
    `"price"` or `"isAdmin"` property which was not expected).
* `minimum` and `maximum` restrict the **range** of numbers.
* `minLength` and `maxLength` restrict the **length** of strings.
* `pattern` restricts the **content** of strings (allow list).

Further keywords: `enum` and `const` for fixed values, `maxItems` and
`uniqueItems` for arrays, and `maxProperties` for objects used as maps.

With this schema, the validator reports, e.g.:
```
[$.author: does not match the regex pattern ^[\p{L} .'-]+$]
[$.title: may only be 200 characters long]
[$.isbn: does not match the regex pattern ^97[89]-[0-9]{10}$]
```

### Pitfalls

* **`pattern` is not anchored**: A regular expression in JSON Schema
    matches **anywhere** in the string. With `"pattern": "[0-9]+"`, the
    value `"abc1<script>"` is valid, because it contains a digit. Always
    use `^` and `$`:

    ```json
    { "type": "string", "pattern": "^[0-9]+$" }
    ```

* **Integers without a range**: `"type": "integer"` accepts numbers of any
    size, e.g. `123456789012345678901234567890`. The problem only shows up
    later, when the value is mapped to `long id`:
    ```
    Numeric value (123456789012345678901234567890) out of range of long
    ```
    With `minimum` and `maximum`, the schema rejects the value:
    ```
    [$.id: must have a maximum value of 2147483647]
    ```

* **`format` depends on the validator**: In draft-07, networknt checks
    `"format": "email"`. From draft 2019-09 on, `format` is only an
    **annotation** by default, unless the validator is configured to assert
    it. For security, we should not rely on `format`, but use a `pattern`.

* **Combining schemas**: `additionalProperties: false` only knows the
    properties of its own schema object. Combined with `allOf`, it rejects
    properties defined in the other schemas. Draft 2019-09 introduced
    `unevaluatedProperties` for this case.

* **Regular expression denial of service (ReDoS)**: A `pattern` with
    catastrophic backtracking, applied to a long string, can block the
    server. Keep patterns simple and limit the input size in the parser
    (see below), because `maxLength` does not prevent the `pattern` from
    being evaluated.

### What JSON Schema Cannot Do: Parser Settings

Some problems occur **while parsing** the JSON document, before the schema
validation starts. They must be handled by the parser configuration.

* **Duplicate keys**: The JSON Schema specification has no keyword to
    detect duplicate keys. By default, Jackson silently keeps the **last**
    value:
    ```
    {"id":1, ..., "id":666}   =>   {"id":666, ...}
    ```
    A strict parser rejects such documents:

    ```Java
    ObjectMapper strictMapper = new ObjectMapper();
    strictMapper.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    ```
    ```
    Duplicate field 'id'
    ```

* **Document size and nesting depth**: A deeply nested document like
    `[[[[...]]]]` can exhaust the stack of a parser. Jackson limits the
    nesting depth (default 1000), the string length, and the number length
    with `StreamReadConstraints`:

    ```Java
    JsonFactory factory = JsonFactory.builder()
            .streamReadConstraints(StreamReadConstraints.builder()
                    .maxNestingDepth(10)
                    .build())
            .build();
    ObjectMapper limitedMapper = new ObjectMapper(factory);
    ```
    ```
    Document nesting depth (11) exceeds the maximum allowed (10, ...)
    ```
    In addition, the server should limit the size of the request body.

* **Parse once**: We validate the `JsonNode` and map the **same**
    `JsonNode` to a Java object. If the validator and the mapper parse the
    text separately, they might interpret it differently (e.g. duplicate
    keys, see `JSON-Mapping-Attack`).

    ```Java
    JsonNode node = mapper.readTree(jsonData);
    Set<ValidationMessage> errors = schema.validate(node);
    if (errors.isEmpty())
    {
        Book book = mapper.treeToValue(node, Book.class);
    }
    ```

### What JSON Schema Does Not Replace

* **Business rules**: Is the ISBN check digit correct? Does the book ID
    exist? Is the user allowed to change this book? These checks are still
    implemented in the application.
* **Output encoding**: A valid `title` must still be **escaped** in an
    HTML page and passed as a **parameter** in an SQL query. Validation
    reduces the attack surface, but it does not replace the defenses
    against injection attacks.

### Handling Schemas Securely

* Load schemas only from the application's own resources, never from the
    client.
* Be careful with `$ref` to **remote URLs**: A validator which loads
    remote schemas can be abused for server-side request forgery (SSRF), or
    the schema can be replaced. Map `$id` and `$ref` to local files.

### Related Topics

* **OpenAPI 3.1** uses JSON Schema (2020-12) to describe request and
    response bodies. The same schema documents and validates an API (see
    `SpringBoot-Swagger`).
* **Bean Validation** (`@NotNull`, `@Size`, `@Pattern`, `@Min` together
    with `@Valid`) is the Java alternative in Spring. It validates the Java
    object after mapping, while a JSON Schema is independent of the
    programming language.
* **Versions**: Draft-07 is still widely used, but the current version is
    **2020-12**. The networknt version 1.0.77 used in this example is quite
    old; newer versions have a changed API.

## References

* [JSON Schema Specification](https://json-schema.org/)

*Egon Teiniker, 2017-2026, GPL v3.0*
