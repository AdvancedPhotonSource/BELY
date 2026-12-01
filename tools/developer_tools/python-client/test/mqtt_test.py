"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Portal -> broker delivery for every MQTT topic reachable through the REST API.

Reactions and the notification test have no REST route; tests/test_mqtt_logbook.py
covers them through the UI. Skipped when BELY_TEST_MQTT=false, paho-mqtt is missing,
or the broker is unreachable (see mqtt_test_support).
"""

from belyApi import LogDocumentOptions, LogEntry
from test import mqtt_test_support as support
from test.bely_test_base import BelyTestBase

SANDBOX_LOGBOOK_ID = 5
SANDBOX_LOGBOOK_NAME = "sandbox"


class MqttApiTest(BelyTestBase):

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.mqtt = support.start_collector_or_skip()

    @classmethod
    def tearDownClass(cls):
        cls.mqtt.stop()
        super().tearDownClass()

    def setUp(self):
        super().setUp()
        self.login_as_user()
        self.mqtt.drain()
        self.document = None

    def tearDown(self):
        # Delete while still logged in (BelyTestBase.tearDown logs out).
        if self.document is not None:
            try:
                self.logbook_api.delete_log_document(self.document.id)
            except Exception as ex:
                print("Cleanup: delete log document %s manually (%s)" % (self.document.id, ex))
        super().tearDown()

    def create_document(self):
        name = "MQTT %s" % self._gen_unique_name()
        options = LogDocumentOptions(name=name, logbook_type_id=SANDBOX_LOGBOOK_ID)
        self.document = self.logbook_api.create_logbook_document(log_document_options=options)
        return self.document

    def add_entry(self, text, parent_log_id=None):
        entry = LogEntry(item_id=self.document.id, parent_log_id=parent_log_id, log_entry=text)
        return self.logbook_api.add_update_log_entry(entry)

    def assert_actor(self, event):
        # Field name as serialized by MqttEntityEvent.getEventTriggedByUsername().
        self.assertEqual(event.get("eventTriggedByUsername"), self.TEST_USER_USERNAME)
        self.assertIn("eventTimestamp", event)

    def assert_log_event(self, event, log_id):
        self.assertEqual(support.get_path(event, "logInfo.id"), log_id)
        self.assertEqual(support.get_path(event, "parentLogDocumentInfo.id"), self.document.id)
        self.assertIn(SANDBOX_LOGBOOK_NAME, [logbook.get("name") for logbook in event.get("logbookList") or []])
        self.assert_actor(event)

    def entity_event(self, topic, entity_name, entity_id):
        return self.mqtt.wait_for(
            topic,
            support.all_of(lambda p: p.get("entityName") == entity_name, support.id_at("entityId", entity_id)),
            description="%s %s" % (entity_name, entity_id))

    def test_document_add_and_delete(self):
        document = self.create_document()
        self.assert_actor(self.entity_event(support.TOPIC_ADD, "ItemDomainLogbook", document.id))

        self.mqtt.drain()
        self.logbook_api.delete_log_document(document.id)
        self.document = None
        self.assert_actor(self.entity_event(support.TOPIC_DELETE, "ItemDomainLogbook", document.id))

    def test_log_entry_lifecycle(self):
        self.create_document()
        self.mqtt.drain()

        entry = self.add_entry("MQTT entry")
        added = self.mqtt.wait_for(support.TOPIC_LOG_ENTRY_ADD, support.id_at("logInfo.id", entry.log_id))
        self.assert_log_event(added, entry.log_id)
        self.entity_event(support.TOPIC_ADD, "Log", entry.log_id)

        self.mqtt.drain()
        entry.log_entry = "MQTT entry edited"
        self.logbook_api.add_update_log_entry(entry)
        updated = self.mqtt.wait_for(support.TOPIC_LOG_ENTRY_UPDATE, support.id_at("logInfo.id", entry.log_id))
        self.assert_log_event(updated, entry.log_id)
        self.assertEqual(updated["textDiff"], "- MQTT entry\n+ MQTT entry edited\n")
        self.entity_event(support.TOPIC_UPDATE, "Log", entry.log_id)

        self.mqtt.drain()
        self.logbook_api.delete_log_entry(self.document.id, entry.log_id)
        deleted = self.mqtt.wait_for(support.TOPIC_LOG_ENTRY_DELETE, support.id_at("logInfo.id", entry.log_id))
        self.assert_log_event(deleted, entry.log_id)
        self.entity_event(support.TOPIC_DELETE, "Log", entry.log_id)

    def test_reply_lifecycle(self):
        self.create_document()
        entry = self.add_entry("MQTT parent entry")
        self.mqtt.drain()

        reply = self.add_entry("MQTT reply", parent_log_id=entry.log_id)
        added = self.mqtt.wait_for(support.TOPIC_LOG_ENTRY_REPLY_ADD, support.id_at("logInfo.id", reply.log_id))
        self.assert_log_event(added, reply.log_id)
        self.assertEqual(support.get_path(added, "parentLogInfo.id"), entry.log_id)
        # Replies publish only on the reply topic, not also as a plain log entry.
        self.mqtt.assert_no_message(support.TOPIC_LOG_ENTRY_ADD, support.id_at("logInfo.id", reply.log_id))

        self.mqtt.drain()
        reply.log_entry = "MQTT reply edited"
        self.logbook_api.add_update_log_entry(reply)
        updated = self.mqtt.wait_for(support.TOPIC_LOG_ENTRY_REPLY_UPDATE, support.id_at("logInfo.id", reply.log_id))
        self.assertEqual(updated["textDiff"], "- MQTT reply\n+ MQTT reply edited\n")

        self.mqtt.drain()
        self.logbook_api.delete_log_entry(self.document.id, reply.log_id)
        deleted = self.mqtt.wait_for(support.TOPIC_LOG_ENTRY_REPLY_DELETE, support.id_at("logInfo.id", reply.log_id))
        self.assertEqual(support.get_path(deleted, "parentLogInfo.id"), entry.log_id)

    def test_search(self):
        search_text = "mqtt-%s*" % self._gen_unique_name()
        self.factory.get_search_api().search_logbook(search_text)
        event = self.mqtt.wait_for(support.TOPIC_SEARCH, lambda p: p.get("searchText") == search_text)
        self.assertEqual(event["source"], "API")
        self.assertIn("caseInsensitive", event["searchOptions"])
