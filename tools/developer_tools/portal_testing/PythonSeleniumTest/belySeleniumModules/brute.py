#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Brute (repeated random interaction) helpers; settings via BELY_TEST_BRUTE_* environment variables.
"""
import os
import random

from selenium.webdriver.support import expected_conditions as EC

from belySeleniumModules.belySeleniumModuleBase import BelySeleniumModuleBase

BRUTE_ITERATIONS = int(os.getenv('BELY_TEST_BRUTE_ITERATIONS', '5'))
REPLACE = 'replace'
ADD = 'add'


def brute_seed():
    """BELY_TEST_BRUTE_SEED replays a run; otherwise a fresh seed (printed by the tests)."""
    seed = os.getenv('BELY_TEST_BRUTE_SEED')
    return int(seed) if seed else random.SystemRandom().randrange(2 ** 32)


class CheckboxMenuBrute(BelySeleniumModuleBase):
    """Change a p:selectCheckboxMenu, close it by clicking outside, verify the selection; repeat with random choices.

    Phase 1 replaces or adds options; phase 2 selects all, then unselects one option per iteration.
    """

    MAX_SELECTED = 3

    def __init__(self, driver, menu_id, seed, rerenders_on_hide=False, label_separator=None):
        super().__init__(driver)
        self.menu_id = menu_id
        self.seed = seed
        self.rng = random.Random(seed)
        # Create page: onHide runs a remoteCommand that re-renders the menu from the server.
        self.rerenders_on_hide = rerenders_on_hide
        # Single-label menus show the selection joined by this separator; None means multiple mode (tokens).
        self.label_separator = label_separator
        self.history = []

    def run(self, iterations=BRUTE_ITERATIONS):
        options = self._checkbox_menu_options(self.menu_id)
        if len(options) < 2:
            raise AssertionError('%s needs at least 2 options, has %s' % (self.menu_id, options))
        self.run_replace_add(options, iterations)
        self.run_select_all_then_unselect(options, iterations)
        return self.history

    def run_replace_add(self, options, iterations):
        added = False
        for iteration in range(1, iterations + 1):
            action = self._next_action(iteration, iterations, options, added)
            added = added or action == ADD
            self._iterate(iteration, action, options)

    def run_select_all_then_unselect(self, options, iterations):
        self._log('select all: check all %d options' % len(options))
        self._checkbox_menu_check_all(self.menu_id)
        self._close_and_verify('select all', set(options))

        # Never unselect the last option: that would just be the empty state again.
        for iteration in range(1, min(iterations, len(options) - 1) + 1):
            selected = self._checkbox_menu_selected(self.menu_id)
            removed = self.rng.choice(selected)
            step = 'unselect iteration %d: uncheck %r (%d selected before)' % (iteration, removed, len(selected))
            self._log(step)
            self._checkbox_menu_open(self.menu_id)
            self._checkbox_menu_set(self.menu_id, removed, False)
            self._close_and_verify(step, set(selected) - {removed})

    def _log(self, step):
        self.history.append(step)
        print('[brute seed=%d] %s %s' % (self.seed, self.menu_id, step))

    def _next_action(self, iteration, iterations, options, added):
        selected = self._checkbox_menu_selected(self.menu_id)
        can_add = len(selected) < min(self.MAX_SELECTED, len(options))
        if iteration == 1 or not can_add:
            return REPLACE
        if iteration == iterations and not added:
            return ADD
        return self.rng.choice((REPLACE, ADD))

    def _iterate(self, iteration, action, options):
        selected = self._checkbox_menu_selected(self.menu_id)
        new = self.rng.choice([option for option in options if option not in selected])
        expected = {new} if action == REPLACE else set(selected) | {new}
        step = 'iteration %d: %s %r (before %s)' % (iteration, action, new, sorted(selected))
        self._log(step)

        self._checkbox_menu_open(self.menu_id)
        if action == REPLACE:
            for label in selected:
                self._checkbox_menu_set(self.menu_id, label, False)
        self._checkbox_menu_set(self.menu_id, new, True)
        self._close_and_verify(step, expected)

    def _close_and_verify(self, step, expected):
        old_menu = self._find_by_id(self.menu_id)
        self._checkbox_menu_close_by_clicking_outside(self.menu_id)
        if self.rerenders_on_hide:
            self._wait_until(EC.staleness_of(old_menu), timeout=self.AJAX_IDLE_TIMEOUT)
        self._wait_for_ui_idle()

        self._verify(step, expected)

    def _verify(self, step, expected):
        actual = set(self._checkbox_menu_selected(self.menu_id))
        display = self._checkbox_menu_display(self.menu_id)
        if self.label_separator is not None and display:
            display = [name.strip() for name in display[0].split(self.label_separator)]
        context = 'seed=%d, %s, %s' % (self.seed, self.menu_id, step)
        if actual != expected:
            raise AssertionError('Selection after closing: missing %s, unexpected %s (%s)'
                                 % (sorted(expected - actual), sorted(actual - expected), context))
        if set(display) != expected:
            raise AssertionError('Displayed selection: missing %s, unexpected %s (%s)'
                                 % (sorted(expected - set(display)), sorted(set(display) - expected), context))
