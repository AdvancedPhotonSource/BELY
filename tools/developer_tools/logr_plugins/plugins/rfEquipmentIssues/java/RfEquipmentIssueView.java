/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import gov.anl.aps.logr.portal.controllers.ItemDomainLogbookController;
import gov.anl.aps.logr.portal.controllers.LoginController;
import gov.anl.aps.logr.portal.model.db.entities.Item;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import gov.anl.aps.logr.portal.model.db.entities.PropertyType;
import gov.anl.aps.logr.portal.model.db.entities.PropertyValue;
import gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues.RfEquipmentIssueMetadata.Field;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.Map;

/**
 * RF summary on the stock document view: reads the stored RF property and saves in-place status edits.
 */
@Named
@RequestScoped
public class RfEquipmentIssueView {

    private static final String PLUGIN_NAME = "rfEquipmentIssues";
    private static final Map<String, String> STATUS_SEVERITY = Map.of(
            "Open", "danger", "Resolved", "success", "Closed", "info", "No Longer Relevant", "secondary");
    private static final Map<String, String> URGENCY_SEVERITY = Map.of(
            "High", "danger", "Moderate", "warning", "Low", "info", "Info", "secondary");

    private boolean typeLoaded;
    private PropertyType type;
    private String selectedStatus;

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

    public String getStatusSeverity(Item document) {
        return STATUS_SEVERITY.getOrDefault(getStatus(document), "secondary");
    }

    public String getUrgencySeverity(Item document) {
        return URGENCY_SEVERITY.getOrDefault(getUrgency(document), "secondary");
    }

    public List<String> getStatusOptions() {
        return RfEquipmentIssueMetadata.STATUS_OPTIONS;
    }

    public String getSelectedStatus() {
        return selectedStatus != null ? selectedStatus : getStatus(getController().getCurrent());
    }

    public void setSelectedStatus(String selectedStatus) {
        this.selectedStatus = selectedStatus;
    }

    public void saveStatus() {
        ItemDomainLogbookController controller = getController();
        ItemDomainLogbook document = controller.getCurrent();
        // Recheck on submit; rendering the editor is not authorization.
        if (document == null || !controller.isPluginDocumentView(PLUGIN_NAME)
                || !LoginController.getInstance().isEntityWriteable(document.getEntityInfo())) {
            SessionUtility.addErrorMessage("Error", "You cannot change the status of this RF issue.");
            return;
        }
        PropertyValue property = findProperty(document);
        if (property == null || selectedStatus == null || !getStatusOptions().contains(selectedStatus)) {
            SessionUtility.addErrorMessage("Error", "Select a valid status.");
            return;
        }
        if (selectedStatus.equals(getStatus(document))) {
            return;
        }
        property.setPropertyMetadataValue(Field.STATUS.getKey(), selectedStatus);
        // Stock update: audit fields, property history, and MQTT update event; reloads on success.
        if (controller.update() == null) {
            // Discard the unsaved change so the session copy matches the database.
            controller.reloadCurrent();
        }
        selectedStatus = null;
    }

    private static ItemDomainLogbookController getController() {
        return ItemDomainLogbookController.getInstance();
    }

    private PropertyValue findProperty(Item document) {
        if (!typeLoaded) {
            type = RfEquipmentIssueMetadata.findStoredType();
            typeLoaded = true;
        }
        return type == null ? null : RfEquipmentIssueMetadata.findProperty(document, type.getId());
    }
}
