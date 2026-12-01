#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.
"""

from belySeleniumModules.belySeleniumModuleBase import BelySeleniumModuleBase
from belySeleniumModules.config import ADMIN_PASSWORD, ADMIN_USERNAME

LOGIN_BUTTON_ID = 'loginButton'
LOGOUT_BUTTON_ID = 'logoutButton'


class Portal(BelySeleniumModuleBase):

    def open_login_dialog(self):
        self._click_on_id(LOGIN_BUTTON_ID)
        self._wait_for_visible_id('loginForm:username')

    def submit_login(self, login, password):
        self._type_in_id('loginForm:username', login)
        self._type_in_id('loginForm:password', password)
        self._click_on_id('loginForm:loginButton')

    def login(self, login=ADMIN_USERNAME, password=ADMIN_PASSWORD):
        self.open_login_dialog()
        self.submit_login(login, password)
        self._wait_for_id(LOGOUT_BUTTON_ID)
        # Login redirects; let the new page finish loading before the next action.
        self._wait_for_ui_idle()

    def logout(self):
        self._clear_notifications()
        self._wait_for_ui_idle()
        # A native click on the admin menubar can be swallowed by menubar hover handling; JS runs the same onclick.
        self._click_using_javascript(self._wait_for_clickable_id(LOGOUT_BUTTON_ID))
        self._wait_for_id(LOGIN_BUTTON_ID)
