/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.entities;

import java.io.Serializable;
import java.util.Collection;
import jakarta.persistence.Basic;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlTransient;

/**
 *
 * @author djarosz
 */
@Entity
@Table(name = "notification_provider_config_key")
@XmlRootElement
@NamedQueries({
    @NamedQuery(name = "NotificationProviderConfigKey.findAll", query = "SELECT n FROM NotificationProviderConfigKey n"),
    @NamedQuery(name = "NotificationProviderConfigKey.findById", query = "SELECT n FROM NotificationProviderConfigKey n WHERE n.id = :id"),
    @NamedQuery(name = "NotificationProviderConfigKey.findByConfigKey", query = "SELECT n FROM NotificationProviderConfigKey n WHERE n.configKey = :configKey"),
    @NamedQuery(name = "NotificationProviderConfigKey.findByDescription", query = "SELECT n FROM NotificationProviderConfigKey n WHERE n.description = :description"),
    @NamedQuery(name = "NotificationProviderConfigKey.findByIsRequired", query = "SELECT n FROM NotificationProviderConfigKey n WHERE n.isRequired = :isRequired"),
    @NamedQuery(name = "NotificationProviderConfigKey.findByDisplayOrder", query = "SELECT n FROM NotificationProviderConfigKey n WHERE n.displayOrder = :displayOrder")})
public class NotificationProviderConfigKey implements Serializable {

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 64)
    @Column(name = "config_key")
    private String configKey;
    @Size(max = 256)
    @Column(name = "description")
    private String description;
    @Basic(optional = false)
    @NotNull
    @Column(name = "is_required")
    private Boolean isRequired;
    @Column(name = "display_order")
    private Integer displayOrder;
    @JoinColumn(name = "notification_provider_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private NotificationProvider notificationProvider;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "notificationProviderConfigKey")
    private Collection<NotificationConfigurationSetting> notificationConfigurationSettingCollection;

    public NotificationProviderConfigKey() {
    }

    public NotificationProviderConfigKey(Integer id) {
        this.id = id;
    }

    public NotificationProviderConfigKey(Integer id, String configKey, Boolean isRequired) {
        this.id = id;
        this.configKey = configKey;
        this.isRequired = isRequired;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(Boolean isRequired) {
        this.isRequired = isRequired;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public NotificationProvider getNotificationProvider() {
        return notificationProvider;
    }

    public void setNotificationProvider(NotificationProvider notificationProvider) {
        this.notificationProvider = notificationProvider;
    }

    @XmlTransient
    public Collection<NotificationConfigurationSetting> getNotificationConfigurationSettingCollection() {
        return notificationConfigurationSettingCollection;
    }

    public void setNotificationConfigurationSettingCollection(Collection<NotificationConfigurationSetting> notificationConfigurationSettingCollection) {
        this.notificationConfigurationSettingCollection = notificationConfigurationSettingCollection;
    }

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (id != null ? id.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        // TODO: Warning - this method won't work in the case the id fields are not set
        if (!(object instanceof NotificationProviderConfigKey)) {
            return false;
        }
        NotificationProviderConfigKey other = (NotificationProviderConfigKey) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "gov.anl.aps.logr.portal.model.db.entities.NotificationProviderConfigKey[ id=" + id + " ]";
    }

}
