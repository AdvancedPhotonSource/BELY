#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.
"""

from selenium.webdriver.common.by import By

from belySeleniumModules.config import USER_PASSWORD, USER_USERNAME
from belySeleniumModules.portal import LOGIN_BUTTON_ID, LOGOUT_BUTTON_ID
from tests.base import BelyPortalTestCase


class PortalTest(BelyPortalTestCase):

    LOGIN_ON_SETUP = False

    def test_invalid_login_credentials(self):
        self.portal.open_login_dialog()
        self.portal.submit_login('logr', 'invalid-password')

        self.assertIn(
            'Username/password combination could not be verified.',
            self.portal._wait_for_growl_containing('Invalid Credentials').text)
        self.assertTrue(self.portal._wait_for_id(LOGIN_BUTTON_ID).is_displayed())
        self.assertFalse(self.driver.find_elements(By.ID, LOGOUT_BUTTON_ID))

    def test_login_and_logout_admin(self):
        self.portal.login()
        self.portal.logout()

    def test_login_and_logout_user(self):
        self.portal.login(USER_USERNAME, USER_PASSWORD)
        self.portal.logout()
