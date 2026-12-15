/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import gov.anl.aps.logr.common.constants.ItemMetadataFieldType;
import gov.anl.aps.logr.common.exceptions.CdbException;
import gov.anl.aps.logr.common.exceptions.InvalidRequest;
import gov.anl.aps.logr.common.exceptions.ObjectAlreadyExists;
import gov.anl.aps.logr.portal.controllers.utilities.ItemDomainLogbookControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.PropertyTypeControllerUtility;
import gov.anl.aps.logr.portal.model.db.beans.PropertyTypeFacade;
import gov.anl.aps.logr.portal.model.db.entities.Domain;
import gov.anl.aps.logr.portal.model.db.entities.Item;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import gov.anl.aps.logr.portal.model.db.entities.PropertyType;
import gov.anl.aps.logr.portal.model.db.entities.PropertyTypeMetadata;
import gov.anl.aps.logr.portal.model.db.entities.PropertyValue;
import gov.anl.aps.logr.portal.model.db.entities.UserInfo;
import gov.anl.aps.logr.portal.view.objects.ItemMetadataFieldInfo;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class RfEquipmentIssueMetadata {

    static final String TYPE_NAME = "RF Equipment Issue Metadata";

    enum Field {
        STATUS("Status"), URGENCY("Urgency"), SECTOR("Sector"), CAVITY("Cavity"), GROUP("Group"), EQUIPMENT("Equipment");

        private final String key;

        Field(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }
    }

    static final List<Field> FIELDS = List.of(Field.values());
    static final List<String> STATUS_OPTIONS = List.of("Open", "Closed", "Resolved", "No Longer Relevant");
    static final List<String> URGENCY_OPTIONS = List.of("Info", "Low", "Moderate", "High");

    private RfEquipmentIssueMetadata() {
    }

    static void attach(ItemDomainLogbookControllerUtility utility, ItemDomainLogbook draft,
            UserInfo user, String path, Map<Field, String> values) throws CdbException {
        PropertyType type = findOrCreate(utility, user);
        PropertyValue property = utility.preparePropertyTypeValueAdd(draft, type, path, null);
        for (Field field : FIELDS) {
            property.setPropertyMetadataValue(field.getKey(), values.get(field));
        }
    }

    static PropertyType findStoredType() {
        return PropertyTypeFacade.getInstance().findByName(TYPE_NAME);
    }

    // The full list includes internal values; the stock display list hides them.
    static PropertyValue findProperty(Item item, Integer propertyTypeId) {
        List<PropertyValue> properties = item == null ? null : item.getPropertyValueList();
        if (properties != null && propertyTypeId != null) {
            for (PropertyValue property : properties) {
                if (property.getPropertyType() != null && propertyTypeId.equals(property.getPropertyType().getId())) {
                    return property;
                }
            }
        }
        return null;
    }

    static String getStoredValue(Item item, Integer propertyTypeId, String key) {
        return getStoredValue(findProperty(item, propertyTypeId), key);
    }

    static String getStoredValue(PropertyValue property, String key) {
        String value = property == null ? null : property.getPropertyMetadataValueForKey(key);
        return value == null ? "" : value;
    }

    private static PropertyType findOrCreate(ItemDomainLogbookControllerUtility utility, UserInfo user) throws CdbException {
        Domain logbook = utility.getDefaultDomain();
        if (logbook.getId() == null) {
            throw new InvalidRequest("The Logbook domain is not configured for RF issue metadata.");
        }

        PropertyTypeFacade facade = PropertyTypeFacade.getInstance();
        PropertyType type = facade.findByName(TYPE_NAME);
        if (type == null) {
            PropertyTypeControllerUtility typeUtility = new PropertyTypeControllerUtility();
            PropertyType newType = typeUtility.createEntityInstance(user);
            newType.setName(TYPE_NAME);
            newType.setDescription("Plugin-managed metadata for RF equipment issues.");
            newType.setIsInternal(true);
            newType.setIsMetadataDynamic(false);
            newType.setAllowedDomainList(new ArrayList<>(List.of(logbook)));
            newType.setPropertyTypeMetadataList(new ArrayList<>());
            for (Field field : FIELDS) {
                String key = field.getKey();
                ItemMetadataFieldInfo info = new ItemMetadataFieldInfo(key, key, null, ItemMetadataFieldType.STRING, null, null);
                newType.getPropertyTypeMetadataList().add(utility.newPropertyTypeMetadataForField(info, newType));
            }

            try {
                return typeUtility.create(newType, user);
            } catch (ObjectAlreadyExists | RuntimeException ex) {
                // Another submit can insert the type before either the utility check or the commit.
                if (!(ex instanceof ObjectAlreadyExists) && !isDuplicateTypeName(ex)) {
                    throw ex;
                }
                type = facade.findByName(TYPE_NAME);
                if (type == null) {
                    throw ex;
                }
            }
        }
        if (!isCompatible(type, logbook)) {
            throw new InvalidRequest("The existing property type '" + TYPE_NAME + "' is incompatible with the RF plugin.");
        }
        return type;
    }

    private static boolean isCompatible(PropertyType type, Domain logbook) {
        return TYPE_NAME.equals(type.getName())
                && Boolean.TRUE.equals(type.getIsActive()) && Boolean.TRUE.equals(type.getIsInternal())
                && Boolean.FALSE.equals(type.getIsDynamic()) && Boolean.FALSE.equals(type.getIsMetadataDynamic())
                && Boolean.FALSE.equals(type.getIsUserWriteable()) && type.getPropertyTypeHandler() == null
                && type.getAllowedDomainList() != null && type.getAllowedDomainList().size() == 1
                && logbook.getId().equals(type.getAllowedDomainList().get(0).getId())
                && type.getPropertyTypeMetadataList() != null && type.getPropertyTypeMetadataList().size() == FIELDS.size()
                && FIELDS.stream().allMatch(field -> {
                    PropertyTypeMetadata definition = type.getPropertyTypeMetadataForKey(field.getKey());
                    return definition != null && !definition.getIsHaveAllowedValues();
                });
    }

    private static boolean isDuplicateTypeName(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && sql.getErrorCode() == 1062
                    && sql.getMessage() != null && sql.getMessage().contains("property_type_u1")) {
                return true;
            }
        }
        return false;
    }
}
