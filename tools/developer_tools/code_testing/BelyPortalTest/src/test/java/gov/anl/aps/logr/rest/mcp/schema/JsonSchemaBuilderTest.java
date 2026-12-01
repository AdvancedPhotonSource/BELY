/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.mcp.schema;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** Plain-Java checks for {@link JsonSchemaBuilder} — no JUnit is wired into this build, so {@link #main} is the runner. */
public class JsonSchemaBuilderTest {

    static void check(boolean condition, String message) {
        assertTrue(message, condition);
    }

    @Test
    public void testRequiredStringPropAppearsInRequiredAndProperties() {
        ObjectNode schema = new JsonSchemaBuilder()
                .requiredStringProp("searchText", "text to search")
                .build();
        check(schema.get("type").asText().equals("object"), "schema type must be object");
        check(schema.get("properties").get("searchText").get("type").asText().equals("string"), "searchText must be string");
        check(schema.get("properties").get("searchText").get("description").asText().equals("text to search"), "description must round-trip");
        check(schema.get("required").toString().contains("searchText"), "searchText must be in required");
    }

    @Test
    public void testOptionalPropIsNotRequired() {
        ObjectNode schema = new JsonSchemaBuilder()
                .stringProp("filter", null)
                .build();
        check(!schema.has("required"), "schema with no required props must omit \"required\" entirely");
    }

    @Test
    public void testIntegerArrayPropShape() {
        ObjectNode schema = new JsonSchemaBuilder()
                .integerArrayProp("logbookTypeIds", "type ids")
                .build();
        ObjectNode prop = (ObjectNode) schema.get("properties").get("logbookTypeIds");
        check(prop.get("type").asText().equals("array"), "must be array type");
        check(prop.get("items").get("type").asText().equals("integer"), "items must be integer type");
    }

    @Test
    public void testEnumPropShape() {
        ObjectNode schema = new JsonSchemaBuilder()
                .enumProp("kind", "which kind", "logbookTypes", "systems", "templates")
                .build();
        ObjectNode prop = (ObjectNode) schema.get("properties").get("kind");
        check(prop.get("enum").size() == 3, "enum must have 3 values");
        check(prop.get("enum").get(0).asText().equals("logbookTypes"), "first enum value must round-trip in order");
        check(!schema.has("required") || !schema.get("required").toString().contains("kind"), "plain enumProp must not be required");
    }

    @Test
    public void testRequiredEnumPropAddsToRequired() {
        ObjectNode schema = new JsonSchemaBuilder()
                .requiredEnumProp("kind", "which kind", "a", "b")
                .build();
        check(schema.get("required").toString().contains("kind"), "requiredEnumProp must add to required");
    }

    @Test
    public void testMultiplePropsAccumulate() {
        ObjectNode schema = new JsonSchemaBuilder()
                .requiredIntegerProp("logDocumentId", null)
                .requiredIntegerProp("logId", null)
                .booleanProp("includeReplies", null)
                .build();
        check(schema.get("properties").size() == 3, "all three properties must be present");
        check(schema.get("required").size() == 2, "only the two required props must be listed");
    }
}
