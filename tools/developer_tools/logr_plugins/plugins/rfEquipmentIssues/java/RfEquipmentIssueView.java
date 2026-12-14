/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import gov.anl.aps.logr.portal.model.db.entities.Item;
import gov.anl.aps.logr.portal.model.db.entities.PropertyType;
import gov.anl.aps.logr.portal.model.db.entities.PropertyValue;
import gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues.RfEquipmentIssueMetadata.Field;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

/**
 * Read model for the RF summary on the stock document view; reads only the stored RF property.
 */
@Named
@RequestScoped
public class RfEquipmentIssueView {

    private boolean typeLoaded;
    private PropertyType type;

    public boolean hasSummary(Item document) {
        return findProperty(document) != null;
    }

    public String getEquipmentPath(Item document) {
        PropertyValue property = findProperty(document);
        String value = property == null ? null : property.getValue();
        return value == null ? "" : value;
    }

    public String getStatus(Item document) {
        return RfEquipmentIssueMetadata.getStoredValue(findProperty(document), Field.STATUS.getKey());
    }

    public String getUrgency(Item document) {
        return RfEquipmentIssueMetadata.getStoredValue(findProperty(document), Field.URGENCY.getKey());
    }

    private PropertyValue findProperty(Item document) {
        if (!typeLoaded) {
            type = RfEquipmentIssueMetadata.findStoredType();
            typeLoaded = true;
        }
        return type == null ? null : RfEquipmentIssueMetadata.findProperty(document, type.getId());
    }
}
