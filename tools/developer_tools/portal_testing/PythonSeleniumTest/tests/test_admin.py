#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Admin pages: users (list, view, edit, xls export), property types, system logs, sessions.
"""
import uuid

from belySeleniumModules.admin import Admin, PROPERTY_TYPE_LIST_FORM, USER_LIST_FORM
from tests.base import BelyPortalTestCase


class AdminTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.admin = Admin(self.driver)

    def test_user_list_view_and_edit(self):
        self.admin.open_user_list()
        self.assertIn('Registered Users', self.admin.page_title())
        self.assertTrue({'logr', 'user'} <= set(self.admin.user_list_usernames()))
        self.admin.open_user_from_list('logr')
        # db/sql/test has no user settings for logr; check the Settings table renders.
        self.assertTrue(self.admin.user_settings_headers(), msg='Settings table not rendered for logr')
        self.admin.edit_current_user_and_return()

    def test_user_list_xls_export(self):
        self.admin.open_user_list()
        self.admin._export_list_to_xls(self, '%s:userInfoExportXlsButton' % USER_LIST_FORM, 'userInfoList.xls')

    def test_property_type_list_xls_export(self):
        self.admin.open_property_type_list()
        self.admin._export_list_to_xls(self, '%s:propertyTypeExportXlsButton' % PROPERTY_TYPE_LIST_FORM,
                                       'propertyTypeList.xls')

    def test_create_and_delete_property_type(self):
        name = 'Selenium property %s' % uuid.uuid4().hex[:8]
        self.assertEqual(self.admin.create_property_type(name), name)
        self.admin.delete_current_property_type()
        self.assertEqual(self.admin.filter_property_types(name), [])

    def test_system_logs_filter(self):
        self.admin.open_system_logs()
        # Every test login writes an 'Authentication Succeeded: <user>' loginInfo entry.
        self.admin.select_log_level('loginInfo')
        rows = self.admin.filter_system_logs('Log Entry', 'Authentication Succeeded')
        self.assertTrue(rows)

    def test_system_sessions(self):
        self.admin.open_system_sessions()
        self.assertIn('System Sessions', self.admin.page_title())
        self.assertTrue(self.admin.system_session_rows(), msg='No sessions listed')
