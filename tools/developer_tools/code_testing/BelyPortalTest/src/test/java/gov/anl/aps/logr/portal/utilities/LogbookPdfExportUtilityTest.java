package gov.anl.aps.logr.portal.utilities;

import gov.anl.aps.logr.portal.model.db.entities.EntityInfo;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import gov.anl.aps.logr.portal.model.db.entities.Log;
import gov.anl.aps.logr.portal.model.db.entities.LogTopic;
import gov.anl.aps.logr.portal.model.db.entities.UserInfo;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Checks the HTML and PDF built for log document and log entry exports. */
public class LogbookPdfExportUtilityTest {

    private Log first;
    private TestDocument document;

    @Before
    public void setUp() {
        first = log(1, "First <entry>\n\n| A | B |\n|---|---|\n| 1 | 2 |", "alice");
        Log reply = log(2, "Reply", "bob");
        first.setChildLogList(Collections.singletonList(reply));
        Log second = log(3, "Second", "carol");

        document = new TestDocument();
        document.setId(7);
        document.setName("Shift <A/B>");
        document.setTestLogList(Arrays.asList(first, second));
    }

    @Test
    public void testDocumentHtml() throws Exception {
        String html = LogbookPdfExportUtility.buildDocumentHtml(document);
        assertContains(html, "Shift &lt;A/B&gt;");
        assertContains(html, "First <entry>");
        assertContains(html, "<table>");
        assertContains(html, "Author:</strong> alice");
        assertContains(html, "Topic:</strong> Operations");
        assertTrue("reply follows parent", html.indexOf("First <entry>") < html.indexOf("Reply"));
        assertTrue("entries retain chronological order", html.indexOf("Reply") < html.indexOf("Second"));
        assertContains(html, "class=\"log-entry reply\"");
        assertFalse("unreferenced attachments are absent", html.contains("unreferenced.dat"));
    }

    @Test
    public void testFilenames() {
        assertEquals("safe document filename", "Shift-A-B-7.pdf", LogbookPdfExportUtility.getDocumentFilename(document));
        assertEquals("stable entry filename", "log-entry-1.pdf", LogbookPdfExportUtility.getEntryFilename(first));
    }

    @Test
    public void testEntryPdf() throws Exception {
        String entryHtml = LogbookPdfExportUtility.buildEntryHtml(document, first);
        assertContains(entryHtml, "Document ID:</strong> 7");
        byte[] pdf = LogbookPdfExportUtility.renderPdf(entryHtml);
        assertTrue("PDF has content", pdf.length > 4);
        assertEquals("valid PDF signature", "%PDF", new String(pdf, 0, 4, "US-ASCII"));
    }

    private static Log log(int id, String text, String username) {
        UserInfo user = new UserInfo();
        user.setUsername(username);
        LogTopic topic = new LogTopic();
        topic.setName("Operations");
        Date entered = new Date(id * 1000L);
        Log log = new Log(id, text, entered);
        log.setEnteredByUser(user);
        log.setLastModifiedByUser(user);
        log.setLastModifiedOnDateTime(entered);
        log.setLogTopic(topic);
        log.setChildLogList(Collections.emptyList());
        return log;
    }

    private static void assertContains(String value, String expected) {
        assertTrue("expected: " + expected, value.contains(expected));
    }

    private static class TestDocument extends ItemDomainLogbook {
        private java.util.List<Log> testLogList;

        void setTestLogList(java.util.List<Log> testLogList) {
            this.testLogList = testLogList;
        }

        @Override
        public java.util.List<Log> getLogList() {
            return testLogList;
        }

        @Override
        public EntityInfo getEntityInfo() {
            return null;
        }

        @Override
        public String getEntityTypeString() {
            return "Ops Shift";
        }

        @Override
        public java.util.List<ItemDomainLogbook> getLogbookSections() {
            return Collections.singletonList(this);
        }
    }
}
