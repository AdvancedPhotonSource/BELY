#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

MQTT events fired from the portal UI: log entries, reactions and the notification test.
Reactions and the notification test have no REST route, so they are covered only here
(API-reachable topics: python-client/test/mqtt_test.py).

Marked ``mqtt`` so the parallel suite deselects it; run serially via sbin/bely_mqtt_test.sh.
Skipped when BELY_TEST_MQTT=false, paho-mqtt is missing, or the broker is unreachable.
"""

import uuid

import pytest

from belySeleniumModules.logbook import Logbook
from belySeleniumModules.notification import NotificationConfiguration
from tests.mqtt_base import MqttPortalTestCase, mqtt_test_support as support

ADMIN_USER_ID = 1


@pytest.mark.mqtt
class LogbookMqttTest(MqttPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)
        self.document_id = None

    def tearDown(self):
        if self.document_id is not None:
            try:
                self.logbook.delete_document(self.document_id)
            except Exception as ex:
                print('Cleanup: delete log document %s manually (%s)' % (self.document_id, ex))
        super().tearDown()

    def test_ui_entry_and_reaction(self):
        self.document_id = self.logbook.create_document('MQTT UI %s' % uuid.uuid4().hex[:8])
        self.wait_for_ui_event(support.TOPIC_ADD,
                               support.all_of(lambda p: p.get('entityName') == 'ItemDomainLogbook',
                                              support.id_at('entityId', self.document_id)),
                               'add of document %s' % self.document_id)

        self.mqtt.drain()
        log_id = self.logbook.add_entry('MQTT UI entry')
        added = self.wait_for_ui_event(support.TOPIC_LOG_ENTRY_ADD, support.id_at('logInfo.id', log_id),
                                       'entry %s' % log_id)
        self.assertEqual(support.get_path(added, 'parentLogDocumentInfo.id'), self.document_id)
        self.assert_actor(added)

        self.mqtt.drain()
        self.logbook.toggle_first_reaction(log_id)
        reaction = self.wait_for_ui_event(support.TOPIC_LOG_REACTION_ADD, support.id_at('parentLogInfo.id', log_id),
                                          'reaction on %s' % log_id)
        self.assertEqual(support.get_path(reaction, 'parentLogDocumentInfo.id'), self.document_id)
        self.assert_actor(reaction)

        self.mqtt.drain()
        self.logbook.toggle_first_reaction(log_id)
        removed = self.wait_for_ui_event(support.TOPIC_LOG_REACTION_DELETE, support.id_at('parentLogInfo.id', log_id),
                                         'reaction removal on %s' % log_id)
        self.assert_actor(removed)


@pytest.mark.mqtt
class NotificationMqttTest(MqttPortalTestCase):

    def test_send_test_notification(self):
        name = 'MQTT email %s' % uuid.uuid4().hex[:8]
        notification = NotificationConfiguration(self.driver)
        notification.open_user_view(ADMIN_USER_ID)
        notification.add_email_configuration(name)
        try:
            self.mqtt.drain()
            notification.send_test_notification(name)
            event = self.wait_for_ui_event(support.TOPIC_NOTIFICATION_TEST,
                                           lambda p: p.get('configurationName') == name,
                                           'test notification for %s' % name)
            self.assertTrue(event.get('notificationEndpoint', '').startswith('mailto:'), msg=event)
            self.assert_actor(event)
        finally:
            notification.delete_configuration(name)
