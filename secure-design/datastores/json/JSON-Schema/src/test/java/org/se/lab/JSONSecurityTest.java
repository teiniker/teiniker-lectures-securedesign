package org.se.lab;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.junit.Assert;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.Set;

public class JSONSecurityTest
{
	private static final String SCHEMA = "./src/test/resources/book-schema.json";
	private static final String SECURE_SCHEMA = "./src/test/resources/book-schema-secure.json";

	private final ObjectMapper mapper = new ObjectMapper();

	/*
	 * Restrict values, not just types
	 */

	@Test
	public void testSecureSchema_ValidBook() throws IOException
	{
		String jsonData =
			"""
				{"id":1,"author":"Joshua Bloch","title":"Effective Java","isbn":"978-0134685991"}
			""";

		Set<ValidationMessage> errors = validate(schemaFromFile(SECURE_SCHEMA), jsonData);

		Assert.assertEquals(0, errors.size());
	}

	@Test
	public void testSecureSchema_ScriptInAuthor() throws IOException
	{
		String jsonData =
			"""
				{"id":1,"author":"<script>alert('XSS')</script>","title":"Effective Java","isbn":"978-0134685991"}
			""";

		// The simple schema only checks the type
		Assert.assertEquals(0, validate(schemaFromFile(SCHEMA), jsonData).size());

		// The secure schema also checks the content (pattern)
		Set<ValidationMessage> errors = validate(schemaFromFile(SECURE_SCHEMA), jsonData);
		System.out.println(errors);
		Assert.assertEquals(1, errors.size());
	}

	@Test
	public void testSecureSchema_TooLongTitle() throws IOException
	{
		String jsonData = "{\"id\":1,\"author\":\"Joshua Bloch\",\"title\":\""
				+ "A".repeat(10_000) + "\",\"isbn\":\"978-0134685991\"}";

		Assert.assertEquals(0, validate(schemaFromFile(SCHEMA), jsonData).size());

		Set<ValidationMessage> errors = validate(schemaFromFile(SECURE_SCHEMA), jsonData);
		System.out.println(errors);
		Assert.assertEquals(1, errors.size());
	}

	@Test
	public void testSecureSchema_InvalidIsbn() throws IOException
	{
		String jsonData =
			"""
				{"id":1,"author":"Joshua Bloch","title":"Effective Java","isbn":"0134685991; DROP TABLE books"}
			""";

		Set<ValidationMessage> errors = validate(schemaFromFile(SECURE_SCHEMA), jsonData);
		System.out.println(errors);
		Assert.assertEquals(1, errors.size());
	}

	/*
	 * Pitfall: "pattern" is not anchored
	 */

	@Test
	public void testPatternNotAnchored() throws IOException
	{
		JsonSchema schema = schemaFromString("""
			{"type":"string", "pattern":"[0-9]+"}
			""");

		// A single digit anywhere in the string is enough!
		Set<ValidationMessage> errors = validate(schema, "\"abc1<script>\"");

		Assert.assertEquals(0, errors.size());
	}

	@Test
	public void testPatternAnchored() throws IOException
	{
		JsonSchema schema = schemaFromString("""
			{"type":"string", "pattern":"^[0-9]+$"}
			""");

		Set<ValidationMessage> errors = validate(schema, "\"abc1<script>\"");
		System.out.println(errors);

		Assert.assertEquals(1, errors.size());
	}

	/*
	 * Pitfall: integers without a range
	 */

	@Test
	public void testHugeInteger() throws IOException
	{
		String jsonData =
			"""
				{"id":123456789012345678901234567890,"author":"Joshua Bloch","title":"Effective Java","isbn":"978-0134685991"}
			""";

		// "type": "integer" accepts any size
		Assert.assertEquals(0, validate(schemaFromFile(SCHEMA), jsonData).size());

		// "minimum" and "maximum" restrict the range
		Set<ValidationMessage> errors = validate(schemaFromFile(SECURE_SCHEMA), jsonData);
		System.out.println(errors);
		Assert.assertEquals(1, errors.size());
	}

	@Test(expected = JsonProcessingException.class)
	public void testHugeInteger_Mapping() throws IOException
	{
		String jsonData =
			"""
				{"id":123456789012345678901234567890,"author":"Joshua Bloch","title":"Effective Java","isbn":"978-0134685991"}
			""";

		// Without a range check, the problem shows up later: the value does
		// not fit into "long id"
		mapper.treeToValue(mapper.readTree(jsonData), Book.class);
	}

	/*
	 * Parser: duplicate keys (cannot be detected by JSON Schema)
	 */

	@Test
	public void testDuplicateKeys_DefaultParser() throws IOException
	{
		JsonNode node = mapper.readTree("""
			{"id":1,"author":"Joshua Bloch","title":"Effective Java","isbn":"978-0134685991", "id":666}
			""");

		// The default parser silently keeps the last value
		Assert.assertEquals(666, node.get("id").asInt());
	}

	@Test(expected = JsonProcessingException.class)
	public void testDuplicateKeys_StrictParser() throws IOException
	{
		ObjectMapper strictMapper = new ObjectMapper();
		strictMapper.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

		strictMapper.readTree("""
			{"id":1,"author":"Joshua Bloch","title":"Effective Java","isbn":"978-0134685991", "id":666}
			""");
	}

	/*
	 * Parser: nesting depth (cannot be limited by JSON Schema before parsing)
	 */

	@Test(expected = JsonProcessingException.class)
	public void testNestingDepth() throws IOException
	{
		JsonFactory factory = JsonFactory.builder()
				.streamReadConstraints(StreamReadConstraints.builder()
						.maxNestingDepth(10)
						.build())
				.build();
		ObjectMapper limitedMapper = new ObjectMapper(factory);

		String jsonData = "[".repeat(100) + "]".repeat(100);

		limitedMapper.readTree(jsonData);
	}

	/*
	 * Parse once: validate the JsonNode and map the same JsonNode
	 */

	@Test
	public void testValidateAndMap() throws IOException
	{
		String jsonData =
			"""
				{"id":1,"author":"Joshua Bloch","title":"Effective Java","isbn":"978-0134685991"}
			""";

		JsonNode node = mapper.readTree(jsonData);
		Set<ValidationMessage> errors = schemaFromFile(SECURE_SCHEMA).validate(node);
		Assert.assertEquals(0, errors.size());

		Book book = mapper.treeToValue(node, Book.class);
		Assert.assertEquals(new Book(1, "Joshua Bloch", "Effective Java", "978-0134685991"), book);
		Assert.assertEquals("Joshua Bloch", book.getAuthor());
	}

	/*
	 * Helper methods
	 */

	private JsonSchema schemaFromFile(String schemaFileName) throws IOException
	{
		File schemaFile = new File(schemaFileName);
		Assert.assertTrue(schemaFile.exists());
		return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7)
				.getSchema(mapper.readTree(schemaFile));
	}

	private JsonSchema schemaFromString(String schema) throws IOException
	{
		return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7)
				.getSchema(mapper.readTree(schema));
	}

	private Set<ValidationMessage> validate(JsonSchema schema, String jsonData) throws IOException
	{
		return schema.validate(mapper.readTree(jsonData));
	}
}
