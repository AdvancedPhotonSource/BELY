#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.
"""
import os
import shutil
import time
import unittest

from selenium import webdriver
from selenium.common.exceptions import TimeoutException

from belySeleniumModules import diagnosticWait
from belySeleniumModules.config import ADMIN_PASSWORD, ADMIN_USERNAME, HEADLESS, PORTAL_URL
from belySeleniumModules.portal import Portal


class BelyPortalTestCase(unittest.TestCase):

    PORTAL_URL = PORTAL_URL
    DATA_PATH = "%s/data-dw" % os.getcwd()
    DOWNLOAD_TIMEOUT = 20
    # Most views need a session; tests of the anonymous portal set this to False.
    LOGIN_ON_SETUP = True
    # Admin by default; user-flow tests log in as the normal user.
    LOGIN_USERNAME = ADMIN_USERNAME
    LOGIN_PASSWORD = ADMIN_PASSWORD

    def setUp(self):
        worker = os.getenv("PYTEST_XDIST_WORKER")
        if worker:
            self.DATA_PATH = os.path.join(self.DATA_PATH, worker)
        self.prepare_download_area()
        opts = webdriver.ChromeOptions()
        prefs = {
            "download.default_directory": self.DATA_PATH,
            # Download PDFs instead of opening them in the built-in viewer.
            "plugins.always_open_pdf_externally": True,
        }
        opts.add_experimental_option("prefs", prefs)
        # Expose browser console errors to timeout diagnostics.
        opts.set_capability("goog:loggingPrefs", {"browser": "SEVERE"})

        if HEADLESS:
            opts.add_argument("headless")
            opts.add_argument("window-size=1920,1080")

        self.driver = webdriver.Chrome(options=opts)
        self.driver.set_window_position(0, 0)
        if not HEADLESS:
            self.driver.maximize_window()
        self.driver.get(self.PORTAL_URL)

        self.portal = Portal(self.driver)
        if self.LOGIN_ON_SETUP:
            self.portal.login(self.LOGIN_USERNAME, self.LOGIN_PASSWORD)

    def _callTestMethod(self, method):
        # Save screenshot/page source while the browser is still open (tearDown quits it).
        try:
            super()._callTestMethod(method)
        except unittest.SkipTest:
            raise
        except Exception as ex:
            self.save_failure_artifacts(ex)
            raise

    def save_failure_artifacts(self, ex):
        # DiagnosticWebDriverWait timeouts already saved theirs.
        if isinstance(ex, TimeoutException) and 'Artifacts:' in str(ex):
            return
        artifacts = diagnosticWait.save_failure_artifacts(self.driver, 'exception-%s' % type(ex).__name__)
        # Printed output lands in the test's failure log (captured stdout section).
        print('Failure artifacts: %s' % artifacts)
        for line in diagnosticWait.collect_page_diagnostics(self.driver):
            print(line)

    def tearDown(self):
        self.driver.quit()

    def prepare_download_area(self):
        if os.path.exists(self.DATA_PATH):
            # Clean up any residual downloads
            for entry in os.scandir(self.DATA_PATH):
                if entry.is_dir():
                    shutil.rmtree(entry.path)
                else:
                    os.remove(entry.path)
        else:
            os.makedirs(self.DATA_PATH)

    def verify_file_downloaded(self, file_name=None):
        """Wait for a finished download; with no name, accept any single file. Returns its path."""
        deadline = time.monotonic() + self.DOWNLOAD_TIMEOUT

        while time.monotonic() < deadline:
            entries = list(os.scandir(self.DATA_PATH))
            partial = [e for e in entries if e.name.endswith('.crdownload')]
            if not partial:
                if file_name is not None:
                    file_path = os.path.join(self.DATA_PATH, file_name)
                    if os.path.exists(file_path):
                        return file_path
                elif entries:
                    return entries[0].path
            time.sleep(0.1)

        self.fail('Downloaded file %s was not found or did not finish downloading (found: %s)'
                  % (file_name or '<any>', [e.name for e in os.scandir(self.DATA_PATH)]))
