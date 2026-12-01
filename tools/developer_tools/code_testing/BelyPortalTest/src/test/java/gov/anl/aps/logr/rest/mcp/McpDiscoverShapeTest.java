/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** Regression guard for the {@code server/discover} shape bug: {@link McpRoute#discover} must match the spec's {@code DiscoverResult}. */
public class McpDiscoverShapeTest {

    static void check(boolean condition, String message) {
        assertTrue(message, condition);
    }

    @Test
    public void testSupportedVersionsIsNonEmptyAndContainsProtocolVersion() {
        ObjectNode result = new McpRoute().discover();
        JsonNode supported = result.get("supportedVersions");
        check(supported != null && supported.isArray() && supported.size() > 0,
                "supportedVersions must be a non-empty array");
        boolean containsCurrent = false;
        for (JsonNode v : supported) {
            if (McpConstants.PROTOCOL_VERSION.equals(v.asText())) {
                containsCurrent = true;
            }
        }
        check(containsCurrent, "supportedVersions must contain " + McpConstants.PROTOCOL_VERSION);
    }

    @Test
    public void testDoesNotUseTheOldFieldName() {
        ObjectNode result = new McpRoute().discover();
        check(!result.has("supportedProtocolVersions"),
                "the old, spec-incorrect field name must not be present");
    }

    @Test
    public void testResultTypeIsComplete() {
        ObjectNode result = new McpRoute().discover();
        check("complete".equals(result.path("resultType").asText()), "resultType must be \"complete\"");
    }

    @Test
    public void testHasCapabilities() {
        ObjectNode result = new McpRoute().discover();
        check(result.has("capabilities"), "discover() result must have capabilities");
        check(result.path("capabilities").has("tools"), "capabilities must advertise tools");
    }

    @Test
    public void testMetaServerInfoNameIsPresent() {
        ObjectNode result = new McpRoute().discover();
        JsonNode metaServerInfo = result.path("_meta").path(McpConstants.META_SERVER_INFO);
        check(McpConstants.SERVER_NAME.equals(metaServerInfo.path("name").asText()),
                "_meta[\"" + McpConstants.META_SERVER_INFO + "\"].name must be \"" + McpConstants.SERVER_NAME + "\"");
    }
}
