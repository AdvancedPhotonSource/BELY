/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.mcp.render;

import java.util.Date;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** Plain-Java checks for {@link McpTextRenderer}'s truncation boundaries; see {@code JsonSchemaBuilderTest} for why no JUnit. */
public class McpTextRendererTest {

    static void check(boolean condition, String message) {
        assertTrue(message, condition);
    }

    @Test
    public void testTruncateAtExactBoundaryIsUnchanged() {
        String text = "0123456789";
        check(McpTextRenderer.truncate(text, 10).equals(text), "text.length() == maxChars must not be truncated");
    }

    @Test
    public void testTruncateOneOverBoundaryIsCut() {
        String text = "0123456789X";
        check(McpTextRenderer.truncate(text, 10).equals("0123456789"), "text.length() == maxChars + 1 must cut to exactly maxChars");
    }

    @Test
    public void testTruncateNullIsEmpty() {
        check(McpTextRenderer.truncate(null, 10).equals(""), "truncate(null, _) must be empty string, not null");
    }

    @Test
    public void testTruncateWithMarkerUnderLimitIsUnchanged() {
        String text = "short";
        check(McpTextRenderer.truncateWithMarker(text, 100, "call X").equals(text), "under the limit, no marker should be appended");
    }

    @Test
    public void testTruncateWithMarkerAtExactBoundaryIsUnchanged() {
        String text = "0123456789";
        check(McpTextRenderer.truncateWithMarker(text, 10, "call X").equals(text), "text.length() == maxChars must not get a marker");
    }

    @Test
    public void testTruncateWithMarkerOverLimitNamesFollowUp() {
        String text = "0123456789XYZ";
        String result = McpTextRenderer.truncateWithMarker(text, 10, "call bely_get_log_entry logId=5");
        check(result.startsWith("0123456789"), "truncated body must be preserved");
        check(result.contains("truncated 3 of 13 chars"), "marker must report exact truncated/total counts, got: " + result);
        check(result.contains("call bely_get_log_entry logId=5"), "marker must name the exact follow-up call");
    }

    @Test
    public void testCollapseWhitespaceTrimsAndCollapses() {
        String text = "  hello \n\n  world\t!  ";
        check(McpTextRenderer.collapseWhitespace(text).equals("hello world !"), "must trim and collapse runs of whitespace to one space");
    }

    @Test
    public void testCollapseWhitespaceNullIsEmpty() {
        check(McpTextRenderer.collapseWhitespace(null).equals(""), "collapseWhitespace(null) must be empty string");
    }

    @Test
    public void testIsoDateNullIsQuestionMark() {
        check(McpTextRenderer.isoDate(null).equals("?"), "isoDate(null) must be \"?\", not throw or return null");
    }

    @Test
    public void testIsoDateFormatsAsUtc() {
        Date epoch = new Date(0L);
        check(McpTextRenderer.isoDate(epoch).equals("1970-01-01T00:00:00Z"), "epoch must format as 1970-01-01T00:00:00Z");
    }

    @Test
    public void testSafeReturnsValueOnSuccess() {
        check(McpTextRenderer.safe(() -> "ok").equals("ok"), "safe() must pass through a successful supplier's value");
    }

    @Test
    public void testSafeReturnsQuestionMarkOnNull() {
        check(McpTextRenderer.safe(() -> null).equals("?"), "safe() must map a null supplier result to \"?\"");
    }

    @Test
    public void testSafeCatchesRuntimeException() {
        String result = McpTextRenderer.safe(() -> {
            throw new NullPointerException("simulated unfetchable lazy relation");
        });
        check(result.equals("?"), "safe() must catch RuntimeException from the supplier and degrade to \"?\"");
    }

    @Test
    public void testNz() {
        check(McpTextRenderer.nz(null).equals(""), "nz(null) must be empty string");
        check(McpTextRenderer.nz("x").equals("x"), "nz(x) must pass through unchanged");
    }

    @Test
    public void testCapResultUnderLimitIsUnchanged() {
        String text = "short result";
        check(McpTextRenderer.capResult(text).equals(text), "under MAX_RESULT_CHARS, capResult must not alter the text");
    }

    @Test
    public void testCapResultOverLimitTruncatesToExactCap() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < McpRenderLimits.MAX_RESULT_CHARS + 500; i++) {
            sb.append('a');
        }
        String result = McpTextRenderer.capResult(sb.toString());
        String[] parts = result.split("\n… \\[result truncated", 2);
        check(parts[0].length() == McpRenderLimits.MAX_RESULT_CHARS,
                "capResult must cut the body to exactly MAX_RESULT_CHARS, got " + parts[0].length());
        check(result.contains("truncated at " + McpRenderLimits.MAX_RESULT_CHARS), "cap marker must name the exact limit");
    }
}
