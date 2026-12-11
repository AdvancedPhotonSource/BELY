/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import gov.anl.aps.logr.portal.controllers.ItemControllerExtensionHelper;
import gov.anl.aps.logr.portal.controllers.ItemDomainLogbookController;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;

@Named
@ViewScoped
public class RfEquipmentIssueController extends ItemControllerExtensionHelper implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String PLUGIN_NAME = "rfEquipmentIssues";
    private static final List<String> STATUS_OPTIONS = List.of("Open", "Closed", "Resolved", "No Longer Relevant");
    private static final List<String> URGENCY_OPTIONS = List.of("Info", "Low", "Moderate", "High");

    private Integer typeId;
    private String typeLabel;
    private String sector;
    private String cavity;
    private String group;
    private String equipment;
    private String status = "Open";
    private String urgency = "Moderate";
    private String description;

    @Override
    protected ItemDomainLogbookController getItemController() {
        return ItemDomainLogbookController.getInstance();
    }

    public void initialize() {
        try {
            typeId = Integer.valueOf(SessionUtility.getRequestParameterValue("et"));
        } catch (NumberFormatException ex) {
            typeId = null;
        }
        EntityType type = getAssignedType();
        typeLabel = type == null ? null : type.getDisplayName();
    }

    private EntityType getAssignedType() {
        ItemDomainLogbookController controller = getItemController();
        return controller.canCurrentUserCreate() ? controller.findPluginListType(typeId, PLUGIN_NAME) : null;
    }

    public boolean isAvailable() {
        return typeLabel != null && getItemController().canCurrentUserCreate();
    }

    public Integer getTypeId() {
        return typeId;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public void sectorChanged() {
        cavity = null;
        cavityChanged();
    }

    public void cavityChanged() {
        group = null;
        groupChanged();
    }

    public void groupChanged() {
        equipment = null;
    }

    public void clear() {
        sector = null;
        sectorChanged();
        status = "Open";
        urgency = "Moderate";
        description = null;
    }

    public List<String> getSectorOptions() {
        return RfEquipmentCatalog.SECTORS;
    }

    public List<String> getCavityOptions() {
        return RfEquipmentCatalog.cavities(sector);
    }

    public List<String> getGroupOptions() {
        return RfEquipmentCatalog.groups(sector, cavity);
    }

    public List<String> getEquipmentOptions() {
        return RfEquipmentCatalog.equipment(sector, cavity, group);
    }

    public String getEquipmentPath() {
        return RfEquipmentCatalog.isValidPath(sector, cavity, group, equipment)
                ? String.join(" › ", sector, cavity, group, equipment) : "No equipment selected.";
    }

    public List<String> getStatusOptions() {
        return STATUS_OPTIONS;
    }

    public List<String> getUrgencyOptions() {
        return URGENCY_OPTIONS;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public String getCavity() {
        return cavity;
    }

    public void setCavity(String cavity) {
        this.cavity = cavity;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getEquipment() {
        return equipment;
    }

    public void setEquipment(String equipment) {
        this.equipment = equipment;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getUrgency() {
        return urgency;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
