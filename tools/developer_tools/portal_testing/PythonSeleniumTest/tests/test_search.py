#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Search page: documents and entries, quick search, advanced mode, no results. Read-only.
"""
import pytest

from selenium.webdriver.common.by import By

from belySeleniumModules.search import SEARCH_VIEW, Search
from tests.base import BelyPortalTestCase

# db/sql/test: same fixtures as python-client/test/search_test.py.
DOCUMENT_QUERY = 'Sample*'
DOCUMENT_NAME = 'Sample log document'
ENTRY_QUERY = 'Top level*'
NO_MATCH_QUERY = 'zzz-selenium-no-match*'


class SearchTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.search = Search(self.driver)

    def test_search_documents(self):
        self.search.search_by_url(DOCUMENT_QUERY)
        self.assertIn(DOCUMENT_NAME, self.search.document_result_names())

    def test_search_log_entries(self):
        self.search.search_by_url(ENTRY_QUERY)
        self.assertTrue(self.search.entry_result_names(), msg='No log entry results for %r' % ENTRY_QUERY)

    def test_search_from_form(self):
        self.search.search_by_url(NO_MATCH_QUERY)
        self.search.search_from_form(DOCUMENT_QUERY)
        self.assertIn(DOCUMENT_NAME, self.search.document_result_names())

    def test_quick_search(self):
        self.search.quick_search(DOCUMENT_QUERY)
        self.assertIn(DOCUMENT_NAME, self.search.document_result_names())

    def test_no_results(self):
        self.search.search_by_url(NO_MATCH_QUERY)
        self.assertEqual(self.search.document_result_names(), [])
        self.assertEqual(self.search.entry_result_names(), [])

    def test_advanced_mode_shows_filters(self):
        self.search.search_by_url(NO_MATCH_QUERY)
        if not self.search.advanced_filters_displayed():
            self.search.toggle_advanced()
        self.assertTrue(self.search.advanced_filters_displayed())
        self.search.toggle_advanced()
        self.assertFalse(self.search.advanced_filters_displayed())


class SearchFirstRequestTest(BelyPortalTestCase):

    LOGIN_ON_SETUP = False

    @pytest.mark.xfail(reason='Pre-existing: search page without a search string as the first request of a session '
                              '(bookmark/external link) fails with HTTP 500 (NPE, SearchController.getSearchOpts). '
                              'Any earlier ajax request sets searchString to "" and hides it.',
                       strict=False)
    def test_open_search_page_as_first_request(self):
        # New session: no earlier page has submitted the menubar quick-search box.
        self.driver.delete_all_cookies()
        self.driver.get('%s/%s' % (self.PORTAL_URL, SEARCH_VIEW))
        self.assertTrue(self.driver.find_elements(By.ID, 'searchForm'), msg='Search page did not render')
