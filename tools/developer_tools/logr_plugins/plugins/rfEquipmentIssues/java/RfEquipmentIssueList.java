/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import gov.anl.aps.logr.portal.model.db.beans.PropertyTypeFacade;
import gov.anl.aps.logr.portal.model.db.entities.Item;
import gov.anl.aps.logr.portal.model.db.entities.PropertyType;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.util.List;

@Named
@RequestScoped
public class RfEquipmentIssueList {

    private static final List<String> KEYS = List.of(
            RfEquipmentIssueMetadata.Field.STATUS.getKey(), RfEquipmentIssueMetadata.Field.URGENCY.getKey());

    private boolean typeLoaded;
    private PropertyType type;

    public List<String> getKeys() {
        return KEYS;
    }

    public boolean isStoredKey(String key) {
        PropertyType storedType = getStoredType();
        return storedType != null && storedType.getPropertyTypeMetadataForKey(key) != null;
    }

    public String getValue(Item item, String key) {
        PropertyType storedType = getStoredType();
        return storedType == null ? "" : RfEquipmentIssueMetadata.getStoredValue(item, storedType.getId(), key);
    }

    private PropertyType getStoredType() {
        if (!typeLoaded) {
            type = PropertyTypeFacade.getInstance().findByName(RfEquipmentIssueMetadata.TYPE_NAME);
            typeLoaded = true;
        }
        return type;
    }
}
