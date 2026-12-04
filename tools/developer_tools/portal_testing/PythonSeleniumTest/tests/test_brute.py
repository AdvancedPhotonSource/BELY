#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Brute tests: repeat a UI interaction with random choices and verify state after each round.
BELY_TEST_BRUTE_ITERATIONS (default 5) sets the rounds; BELY_TEST_BRUTE_SEED replays a printed seed.
"""
import pytest

from belySeleniumModules.brute import CheckboxMenuBrute, brute_seed
from belySeleniumModules.logbook import Logbook
from belySeleniumModules.search import SYSTEM_MENU, Search
from tests.base import BelyPortalTestCase

pytestmark = pytest.mark.brute


class SystemDropdownBruteTest(BelyPortalTestCase):
    """System p:selectCheckboxMenu: replace/add, then select all and unselect; click outside, verify each time."""

    def setUp(self):
        super().setUp()
        self.seed = brute_seed()
        print('Brute seed: %d (replay with BELY_TEST_BRUTE_SEED=%d)' % (self.seed, self.seed))

    def test_create_page_system_dropdown(self):
        logbook = Logbook(self.driver)
        logbook.open_create_page()
        # Name is required; when it is empty, menu close validation keeps the System choice out of the model.
        logbook.set_create_page_name('selenium brute system dropdown')
        # Never saved: tearDown closes the browser, so no document is created.
        CheckboxMenuBrute(self.driver, logbook.create_page_system_menu_id(), self.seed,
                          rerenders_on_hide=True, label_separator=' | ').run()

    def test_search_page_system_dropdown(self):
        Search(self.driver).open_advanced()
        CheckboxMenuBrute(self.driver, SYSTEM_MENU, self.seed).run()
