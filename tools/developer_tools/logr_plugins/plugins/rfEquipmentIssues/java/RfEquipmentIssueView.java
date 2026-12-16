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
 * RF summary on the stock document view: reads the stored RF property and saves in-place status and urgency edits.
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
    private String selectedUrgency;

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

    public List<String> getUrgencyOptions() {
        return RfEquipmentIssueMetadata.URGENCY_OPTIONS;
    }

    public String getSelectedStatus() {
        return selectedStatus != null ? selectedStatus : getStatus(getController().getCurrent());
    }

    public void setSelectedStatus(String selectedStatus) {
        this.selectedStatus = selectedStatus;
    }

    public String getSelectedUrgency() {
        return selectedUrgency != null ? selectedUrgency : getUrgency(getController().getCurrent());
    }

    public void setSelectedUrgency(String selectedUrgency) {
        this.selectedUrgency = selectedUrgency;
    }

    public void saveStatus() {
        saveField(Field.STATUS, selectedStatus, getStatusOptions());
        selectedStatus = null;
    }

    public void saveUrgency() {
        saveField(Field.URGENCY, selectedUrgency, getUrgencyOptions());
        selectedUrgency = null;
    }

    private void saveField(Field field, String selected, List<String> options) {
        String label = field.getKey().toLowerCase();
        ItemDomainLogbookController controller = getController();
        ItemDomainLogbook document = controller.getCurrent();
        // Recheck on submit; rendering the editor is not authorization.
        if (document == null || !controller.isPluginDocumentView(PLUGIN_NAME)
                || !LoginController.getInstance().isEntityWriteable(document.getEntityInfo())) {
            SessionUtility.addErrorMessage("Error", "You cannot change the " + label + " of this RF issue.");
            return;
        }
        PropertyValue property = findProperty(document);
        if (property == null || selected == null || !options.contains(selected)) {
            SessionUtility.addErrorMessage("Error", "Select a valid " + label + ".");
            return;
        }
        if (selected.equals(RfEquipmentIssueMetadata.getStoredValue(property, field.getKey()))) {
            return;
        }
        property.setPropertyMetadataValue(field.getKey(), selected);
        // Stock update: audit fields, property history, and MQTT update event; reloads on success.
        if (controller.update() == null) {
            // Discard the unsaved change so the session copy matches the database.
            controller.reloadCurrent();
        }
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
