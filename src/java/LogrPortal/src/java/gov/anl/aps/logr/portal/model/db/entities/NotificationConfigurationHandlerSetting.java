/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.entities;

import java.io.Serializable;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 *
 * @author djarosz
 */
@Entity
@Table(name = "notification_configuration_handler_setting")
@XmlRootElement
@NamedQueries({
    @NamedQuery(name = "NotificationConfigurationHandlerSetting.findAll", query = "SELECT n FROM NotificationConfigurationHandlerSetting n"),
    @NamedQuery(name = "NotificationConfigurationHandlerSetting.findById", query = "SELECT n FROM NotificationConfigurationHandlerSetting n WHERE n.id = :id"),
    @NamedQuery(name = "NotificationConfigurationHandlerSetting.findByConfigValue", query = "SELECT n FROM NotificationConfigurationHandlerSetting n WHERE n.configValue = :configValue")})
public class NotificationConfigurationHandlerSetting implements Serializable {

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 256)
    @Column(name = "config_value")
    private String configValue;
    @JoinColumn(name = "notification_configuration_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private NotificationConfiguration notificationConfiguration;
    @JoinColumn(name = "notification_handler_config_key_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private NotificationHandlerConfigKey notificationHandlerConfigKey;

    public NotificationConfigurationHandlerSetting() {
    }

    public NotificationConfigurationHandlerSetting(Integer id) {
        this.id = id;
    }

    public NotificationConfigurationHandlerSetting(Integer id, String configValue) {
        this.id = id;
        this.configValue = configValue;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }

    public NotificationConfiguration getNotificationConfiguration() {
        return notificationConfiguration;
    }

    public void setNotificationConfiguration(NotificationConfiguration notificationConfiguration) {
        this.notificationConfiguration = notificationConfiguration;
    }

    public NotificationHandlerConfigKey getNotificationHandlerConfigKey() {
        return notificationHandlerConfigKey;
    }

    public void setNotificationHandlerConfigKey(NotificationHandlerConfigKey notificationHandlerConfigKey) {
        this.notificationHandlerConfigKey = notificationHandlerConfigKey;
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
        if (!(object instanceof NotificationConfigurationHandlerSetting)) {
            return false;
        }
        NotificationConfigurationHandlerSetting other = (NotificationConfigurationHandlerSetting) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "gov.anl.aps.logr.portal.model.db.entities.NotificationConfigurationHandlerSetting[ id=" + id + " ]";
    }

}
