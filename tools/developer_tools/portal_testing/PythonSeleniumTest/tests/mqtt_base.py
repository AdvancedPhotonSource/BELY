#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Shared base for Selenium MQTT tests. Subclasses must be marked ``@pytest.mark.mqtt``
so the parallel suite deselects them; run serially via sbin/bely_mqtt_test.sh.
"""

import os
import sys
import unittest

from belySeleniumModules.config import ADMIN_USERNAME
from tests.base import BelyPortalTestCase

# Shared subscriber helper lives with the API tests.
SUPPORT_DIR = os.path.abspath(os.path.join(
    os.path.dirname(__file__), '..', '..', '..', 'python-client', 'test'))
if os.path.isdir(SUPPORT_DIR) and SUPPORT_DIR not in sys.path:
    sys.path.append(SUPPORT_DIR)

try:
    import mqtt_test_support
except ImportError:
    mqtt_test_support = None

UI_EVENT_TIMEOUT = 30


class MqttPortalTestCase(BelyPortalTestCase):

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        if mqtt_test_support is None:
            raise unittest.SkipTest('mqtt_test_support not importable; expected it in %s' % SUPPORT_DIR)
        # Connect before the browser starts so an unavailable broker skips cheaply.
        cls.mqtt = mqtt_test_support.start_collector_or_skip()

    @classmethod
    def tearDownClass(cls):
        cls.mqtt.stop()
        super().tearDownClass()

    def wait_for_ui_event(self, topic, predicate, description):
        return self.mqtt.wait_for(topic, predicate,
                                  timeout=max(UI_EVENT_TIMEOUT, self.mqtt.settings.timeout),
                                  description=description)

    def assert_actor(self, event, username=ADMIN_USERNAME):
        # Field name as serialized by the portal (getEventTriggedByUsername).
        self.assertEqual(event.get('eventTriggedByUsername'), username)
        self.assertIn('eventTimestamp', event)
