#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Logbook document lists: load, filter, sort, paginate, open a document. Read-only on test data.
Logbook lists set listExportable=false, so xls export is covered on other lists (T3).
"""

from urllib.parse import urlsplit

from selenium.webdriver.common.by import By

from belySeleniumModules import logbook
from belySeleniumModules.logbook import Logbook
from tests.base import BelyPortalTestCase

# db/sql/test: 76 operations documents (test_doc_0..74 and one earlier shift), listed 25 per page.
OPS_FILTER_TEXT = 'test_doc_7'
SANDBOX_DOCUMENT = 'Sample log document'


class LogbookListTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)

    def test_lists_load(self):
        expected_titles = [
            (logbook.SANDBOX_LIST, 'Sandbox Log Document List'),
            (logbook.OPS_LIST, 'Operations Log Document List'),
            (logbook.SR_STUDIES_LIST, 'SR Studies Log Document List'),
            (logbook.FULL_LIST, 'All Log Documents'),
            (logbook.TEMPLATE_LIST, 'Log Document Template List'),
        ]
        for list_path, title in expected_titles:
            with self.subTest(list_path=list_path):
                self.logbook.open_list(list_path)
                self.assertIn(title, self.logbook.page_title())
                self.assertIn('Name', self.logbook.list_column_headers())

    def test_permalinks_route_to_builtin_lists(self):
        cases = (
            (5, 'list', 'Sandbox Log Document List'),
            (4, 'opsList', 'Operations Log Document List'),
            (7, 'studiesList', 'SR Studies Log Document List'),
            (2, 'studiesList', 'SR Studies Log Document List'),  # Machine Studies → first child
            (-1, 'fullList', 'All Log Documents'),
        )
        for type_id, view, title in cases:
            with self.subTest(type_id=type_id):
                self.logbook.open_list(f'{logbook.LOGBOOK_VIEWS}/list?et={type_id}')
                path = urlsplit(self.driver.current_url).path.removesuffix('.xhtml')
                self.assertTrue(path.endswith(f'/{logbook.LOGBOOK_VIEWS}/{view}'), path)
                self.assertEqual(title, self.logbook.page_title())

    def test_invalid_permalink_does_not_reuse_previous_type(self):
        for type_id in ('bogus', '2147483647'):
            with self.subTest(type_id=type_id):
                self.logbook.open_list(logbook.SANDBOX_LIST)
                self.driver.get(f'{self.PORTAL_URL}/{logbook.LOGBOOK_VIEWS}/list?et={type_id}')
                path = urlsplit(self.driver.current_url).path.removesuffix('.xhtml')
                self.assertTrue(path.endswith('/views/error/invalidRequest'), path)
                self.assertIn('Invalid Request', self.driver.title)
                self.assertFalse(self.driver.find_elements(By.ID, logbook.LIST_TABLE))

    def test_full_list_shows_logbook_column(self):
        self.logbook.open_list(logbook.FULL_LIST)
        self.assertIn('Logbook', self.logbook.list_column_headers())
        self.assertTrue(self.logbook.list_names())

    def test_filter_by_name(self):
        self.logbook.open_list(logbook.OPS_LIST)
        unfiltered = self.logbook.list_names()
        names = self.logbook.filter_by_name(OPS_FILTER_TEXT)
        self.assertTrue(names, msg='Filter returned no rows')
        self.assertLess(len(names), len(unfiltered))
        for name in names:
            self.assertIn(OPS_FILTER_TEXT, name)

    def test_sort_by_name(self):
        self.logbook.open_list(logbook.OPS_LIST)
        names = self.logbook.sort_by_name()
        ascending = sorted(names, key=str.lower)
        self.assertIn(names, (ascending, list(reversed(ascending))),
                      msg='Names not sorted after clicking the Name header: %s' % names)
        reversed_names = self.logbook.sort_by_name()
        self.assertEqual(reversed_names, sorted(reversed_names, key=str.lower,
                                                reverse=names == ascending))

    def test_paginate(self):
        self.logbook.open_list(logbook.OPS_LIST)
        first_page = self.logbook.list_names()
        second_page = self.logbook.go_to_page(2)
        self.assertEqual(self.logbook.active_page(), '2')
        self.assertTrue(second_page)
        self.assertFalse(set(first_page) & set(second_page), msg='Pages 1 and 2 share rows')

    def test_open_document_from_list(self):
        self.logbook.open_list(logbook.SANDBOX_LIST)
        # Filter first: documents created by other tests can push it off the first page.
        self.logbook.filter_by_name(SANDBOX_DOCUMENT)
        self.logbook.open_document_from_list(SANDBOX_DOCUMENT)
        self.assertIn(SANDBOX_DOCUMENT, self.logbook.document_headings())
