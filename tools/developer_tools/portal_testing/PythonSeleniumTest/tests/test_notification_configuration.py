#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Notification configurations (user view page) and the unsubscribe page.
"""
import uuid

from belySeleniumModules.notification import NotificationConfiguration
from tests.base import BelyPortalTestCase

ADMIN_USER_ID = 1


class NotificationConfigurationTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.notification = NotificationConfiguration(self.driver)

    def test_add_and_delete_email_configuration(self):
        name = 'Selenium email %s' % uuid.uuid4().hex[:8]
        self.notification.open_user_view(ADMIN_USER_ID)
        self.assertNotIn(name, self.notification.config_names())
        self.notification.add_email_configuration(name)
        try:
            self.assertIn(name, self.notification.config_names())
        finally:
            self.notification.delete_configuration(name)
        self.assertNotIn(name, self.notification.config_names())

    def test_unsubscribe_without_parameters(self):
        text = self.notification.open_unsubscribe()
        self.assertIn('Invalid unsubscribe request', text)
