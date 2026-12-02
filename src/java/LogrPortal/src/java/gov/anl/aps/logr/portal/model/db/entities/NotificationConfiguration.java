/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import gov.anl.aps.logr.common.utilities.HttpLinkUtility;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
@Table(name = "notification_configuration")
@XmlRootElement
@NamedQueries({
    @NamedQuery(name = "NotificationConfiguration.findAll", query = "SELECT n FROM NotificationConfiguration n"),
    @NamedQuery(name = "NotificationConfiguration.findById", query = "SELECT n FROM NotificationConfiguration n WHERE n.id = :id"),
    @NamedQuery(name = "NotificationConfiguration.findByName", query = "SELECT n FROM NotificationConfiguration n WHERE n.name = :name"),
    @NamedQuery(name = "NotificationConfiguration.findByDescription", query = "SELECT n FROM NotificationConfiguration n WHERE n.description = :description"),
    @NamedQuery(name = "NotificationConfiguration.findByNotificationEndpoint", query = "SELECT n FROM NotificationConfiguration n WHERE n.notificationEndpoint = :notificationEndpoint")})
public class NotificationConfiguration extends CdbEntity implements Serializable {

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 64)
    @Column(name = "name")
    private String name;
    @Size(max = 256)
    @Column(name = "description")
    private String description;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 256)
    @Column(name = "notification_endpoint")
    private String notificationEndpoint;
    @JoinColumn(name = "notification_provider_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private NotificationProvider notificationProvider;
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    @ManyToOne(optional = true)
    private UserInfo userInfo;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "notificationConfiguration")
    private Collection<NotificationConfigurationHandlerSetting> notificationConfigurationHandlerSettingCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "notificationConfiguration")
    private Collection<NotificationConfigurationSetting> notificationConfigurationSettingCollection;

    // Variables for create/update notificaiton configuration
    private transient List<NotificationProviderConfigKey> providerConfigKeys = new ArrayList<>();
    private transient Map<Integer, String> configSettings = new HashMap<>();  // config key ID -> value
    private transient Map<Integer, Boolean> handlerPreferences = new HashMap<>();    // handler key ID -> enabled

    // Self-populating maps keyed by name for API serialization
    private transient Map<String, Boolean> handlerPreferencesByName = new HashMap<>();
    private transient Map<String, String> configSettingsByName = new HashMap<>();

    private transient String displayNotificationEndpoint;

    // Transient fields for unsubscribe flow
    public enum UnsubscribeState {
        LOGIN_REQUIRED, ERROR, ALREADY_UNSUBSCRIBED, CONFIRM, SUCCESS
    }

    private transient NotificationHandlerConfigKey unsubscribeHandlerConfigKey;
    private transient String unsubscribeError;
    private transient UnsubscribeState unsubscribeState;
    private transient boolean unsubscribeForOtherUser = false;

    public NotificationConfiguration() {
    }

    public NotificationConfiguration(Integer id) {
        this.id = id;
    }

    public NotificationConfiguration(Integer id, String name, String notificationEndpoint) {
        this.id = id;
        this.name = name;
        this.notificationEndpoint = notificationEndpoint;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getNotificationEndpoint() {
        return notificationEndpoint;
    }

    public void setNotificationEndpoint(String notificationEndpoint) {
        this.notificationEndpoint = notificationEndpoint;
    }

    @JsonIgnore
    public String getDisplayNotificationEndpoint() {
        if (displayNotificationEndpoint == null && notificationEndpoint != null) {
            displayNotificationEndpoint = HttpLinkUtility.prepareHttpLinkDisplayValue(notificationEndpoint);
        }
        return displayNotificationEndpoint;
    }

    public String getNotificationProviderName() {
        return notificationProvider.getName();
    }

    @JsonIgnore
    public NotificationProvider getNotificationProvider() {
        return notificationProvider;
    }

    public void setNotificationProvider(NotificationProvider notificationProvider) {
        this.notificationProvider = notificationProvider;
    }

    public String getUsername() {
        if (userInfo == null) {
            return null;
        }

        return userInfo.getUsername();

    }

    @JsonIgnore
    public UserInfo getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(UserInfo userInfo) {
        this.userInfo = userInfo;
    }

    @JsonIgnore
    @XmlTransient
    public Collection<NotificationConfigurationHandlerSetting> getNotificationConfigurationHandlerSettingCollection() {
        return notificationConfigurationHandlerSettingCollection;
    }

    public void setNotificationConfigurationHandlerSettingCollection(Collection<NotificationConfigurationHandlerSetting> notificationConfigurationHandlerSettingCollection) {
        this.notificationConfigurationHandlerSettingCollection = notificationConfigurationHandlerSettingCollection;
    }

    @JsonIgnore
    @XmlTransient
    public Collection<NotificationConfigurationSetting> getNotificationConfigurationSettingCollection() {
        return notificationConfigurationSettingCollection;
    }

    public void setNotificationConfigurationSettingCollection(Collection<NotificationConfigurationSetting> notificationConfigurationSettingCollection) {
        this.notificationConfigurationSettingCollection = notificationConfigurationSettingCollection;
    }

    public boolean isNewEntity() {
        return getId() == null;
    }

    @JsonIgnore
    public List<NotificationProviderConfigKey> getProviderConfigKeys() {
        return providerConfigKeys;
    }

    public void setProviderConfigKeys(List<NotificationProviderConfigKey> providerConfigKeys) {
        this.providerConfigKeys = providerConfigKeys;
    }

    @JsonIgnore
    public Map<Integer, String> getConfigSettings() {
        return configSettings;
    }

    public void setConfigSettings(Map<Integer, String> configSettings) {
        this.configSettings = configSettings;
    }

    @JsonIgnore
    public Map<Integer, Boolean> getHandlerPreferences() {
        return handlerPreferences;
    }

    public void setHandlerPreferences(Map<Integer, Boolean> handlerPreferences) {
        this.handlerPreferences = handlerPreferences;
    }

    public Map<String, Boolean> getHandlerPreferencesByName() {
        if (handlerPreferencesByName.isEmpty()
                && notificationConfigurationHandlerSettingCollection != null) {
            for (NotificationConfigurationHandlerSetting setting
                    : notificationConfigurationHandlerSettingCollection) {
                handlerPreferencesByName.put(
                        setting.getNotificationHandlerConfigKey().getConfigKey(),
                        "true".equalsIgnoreCase(setting.getConfigValue()));
            }
        }
        return handlerPreferencesByName;
    }

    public void setHandlerPreferencesByName(Map<String, Boolean> handlerPreferencesByName) {
        this.handlerPreferencesByName = handlerPreferencesByName;
    }

    public Map<String, String> getConfigSettingsByName() {
        if (configSettingsByName.isEmpty()
                && notificationConfigurationSettingCollection != null) {
            for (NotificationConfigurationSetting setting
                    : notificationConfigurationSettingCollection) {
                configSettingsByName.put(
                        setting.getNotificationProviderConfigKey().getConfigKey(),
                        setting.getConfigValue());
            }
        }
        return configSettingsByName;
    }

    public void setConfigSettingsByName(Map<String, String> configSettingsByName) {
        this.configSettingsByName = configSettingsByName;
    }

    @JsonIgnore
    public NotificationHandlerConfigKey getUnsubscribeHandlerConfigKey() {
        return unsubscribeHandlerConfigKey;
    }

    public void setUnsubscribeHandlerConfigKey(NotificationHandlerConfigKey unsubscribeHandlerConfigKey) {
        this.unsubscribeHandlerConfigKey = unsubscribeHandlerConfigKey;
    }

    @JsonIgnore
    public String getUnsubscribeError() {
        return unsubscribeError;
    }

    public void setUnsubscribeError(String unsubscribeError) {
        this.unsubscribeError = unsubscribeError;
    }

    @JsonIgnore
    public UnsubscribeState getUnsubscribeState() {
        return unsubscribeState;
    }

    public void setUnsubscribeState(UnsubscribeState unsubscribeState) {
        this.unsubscribeState = unsubscribeState;
    }

    @JsonIgnore
    public boolean isUnsubscribeForOtherUser() {
        return unsubscribeForOtherUser;
    }

    public void setUnsubscribeForOtherUser(boolean unsubscribeForOtherUser) {
        this.unsubscribeForOtherUser = unsubscribeForOtherUser;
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
        if (!(object instanceof NotificationConfiguration)) {
            return false;
        }
        NotificationConfiguration other = (NotificationConfiguration) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "gov.anl.aps.logr.portal.model.db.entities.NotificationConfiguration[ id=" + id + " ]";
    }

}
