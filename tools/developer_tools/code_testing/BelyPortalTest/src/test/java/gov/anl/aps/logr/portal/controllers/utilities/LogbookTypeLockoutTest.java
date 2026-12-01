/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.controllers.utilities;

import gov.anl.aps.logr.common.exceptions.InvalidObjectState;
import gov.anl.aps.logr.portal.model.db.entities.Domain;
import gov.anl.aps.logr.portal.model.db.entities.EntityInfo;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class LogbookTypeLockoutTest {

    static void check(boolean condition, String message) {
        assertTrue(message, condition);
    }

    @Test
    public void testGroupingTypeIsRejected() throws Exception {
        EntityType parent = new EntityType(1, "Operations");
        parent.setDisplayName("Operations");
        EntityType child = new EntityType(2, "Storage-Ring");
        parent.setEntityTypeChildren(new ArrayList<>(Arrays.asList(child)));

        try {
            new ItemDomainLogbookControllerUtility().completeCreateEntityInstance(
                    new ItemDomainLogbook(), parent, null, false);
            fail("a grouping type must be rejected");
        } catch (InvalidObjectState ex) {
            check(ex.getMessage().contains("grouping logbook type"),
                    "the rejection must explain that the type is a grouping type");
        }
    }

    @Test
    public void testNullTypeIsRejected() throws Exception {
        try {
            new ItemDomainLogbookControllerUtility().completeCreateEntityInstance(
                    new ItemDomainLogbook(), null, null, false);
            fail("a null logbook type must be rejected");
        } catch (InvalidObjectState ex) {
            check(ex.getMessage().contains("required"),
                    "the rejection must explain that a logbook type is required");
        }
    }

    @Test
    public void testLeafTypeIsAccepted() throws Exception {
        EntityType leaf = new EntityType(1, "Storage-Ring");
        leaf.setEntityTypeChildren(new ArrayList<>());
        Domain domain = new Domain();
        domain.setAllowedEntityTypeList(new ArrayList<>(Arrays.asList(leaf)));
        ItemDomainLogbook document = new ItemDomainLogbook();
        document.init(domain, new EntityInfo());

        ItemDomainLogbook result = new ItemDomainLogbookControllerUtility()
                .completeCreateEntityInstance(document, leaf, null, false);

        check(result == document, "the utility must return the supplied document");
        check(result.getEntityTypeList().size() == 1
                && result.getEntityTypeList().get(0).equals(leaf),
                "the leaf type must be assigned to the document");
    }
}
