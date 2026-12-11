#!/usr/bin/env python3
"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.
"""

import os
from pathlib import Path
import re
import shutil
from ..plugin_configuration import PluginConfiguration

CDB_XHTML_PLUGIN_PATH = '%s/%s/web/views/plugins/private'
CDB_PAGES_PLUGIN_PATH = '%s/%s/web/views/plugins/pages'
CDB_JAVA_PLUGIN_PATH = '%s/%s/src/java/gov/anl/aps/logr/portal/plugins/support'

CDB_PORTAL_CODE_PATH = 'src/java/LogrPortal'

JAVA_CONFIGURATION_EXT = 'properties'

class CdbPlugin():
    def __init__(self, plugin_name, cdb_plugin_directory, cdb_dist_directory):
        self.plugin_name = plugin_name

        (self.xhtml_path, self.java_path) = self.generate_saved_paths(cdb_plugin_directory)
        (self.deploy_xhtml_path, self.deploy_java_path) = self.generate_deployed_paths(
            cdb_dist_directory)
        self.pages_path = os.path.join(cdb_plugin_directory, plugin_name, 'pages')
        self.deploy_pages_path = os.path.join(self.get_pages_plugin_path(cdb_dist_directory), plugin_name)

    def has_pages(self):
        return Path(self.pages_path).is_dir() and not Path(self.pages_path).is_symlink()

    def has_deployed_pages(self):
        return Path(self.deploy_pages_path).is_dir() and not Path(self.deploy_pages_path).is_symlink()

    def has_xhtml(self):
        return self.__validate_path(self.xhtml_path)

    def has_java(self):
        return self.__validate_path(self.java_path)

    def has_deployed_java(self):
        return self.__validate_path(self.deploy_java_path)

    def has_deployed_xhtml(self):
        return self.__validate_path(self.deploy_xhtml_path)

    def copy_plugin_to_distribution(self):
        if self.has_deployed_java():
            shutil.rmtree(self.deploy_java_path)
        if self.has_deployed_xhtml():
            shutil.rmtree(self.deploy_xhtml_path)

        if self.has_java():
            shutil.copytree(self.java_path, self.deploy_java_path)
        if self.has_xhtml():
            shutil.copytree(self.xhtml_path, self.deploy_xhtml_path)
        self.__replace_pages(self.pages_path, self.deploy_pages_path)

    def get_deployed_custom_list_value(self):
        value = f'plugin:{self.plugin_name}'
        # Match the portal's Custom List name and length checks.
        if len(value) <= 64 and re.fullmatch(r'[A-Za-z0-9_][A-Za-z0-9_-]*', self.plugin_name):
            if self.has_deployed_pages() and Path(self.deploy_pages_path, 'list.xhtml').is_file():
                return value
        return None

    def save_plugin_to_saved_plugins_directory(self):
        if not (self.has_deployed_java() or self.has_deployed_xhtml() or self.has_deployed_pages()):
            return
        java_backup_dir = None
        if self.has_java():
            # Prevent configuration copy
            java_backup_dir = PluginConfiguration.backup_original_plugin_configurations(self.java_path,
                                                                                        JAVA_CONFIGURATION_EXT)
            shutil.rmtree(self.java_path)
        if self.has_xhtml():
            shutil.rmtree(self.xhtml_path)

        if self.has_deployed_java():
            shutil.copytree(self.deploy_java_path, self.java_path)
            # Restore the configuration backups
            PluginConfiguration.restore_configuration(java_backup_dir, self.java_path)
        if self.has_deployed_xhtml():
            shutil.copytree(self.deploy_xhtml_path, self.xhtml_path)
        self.__replace_pages(self.deploy_pages_path, self.pages_path)

    def remove_plugin_from_distribution(self):
        if self.has_deployed_xhtml():
            shutil.rmtree(self.deploy_xhtml_path)
        if self.has_deployed_java():
            shutil.rmtree(self.deploy_java_path)
        self.__remove_pages(self.deploy_pages_path)

    @staticmethod
    def __remove_pages(path):
        path = Path(path)
        if path.is_symlink():
            path.unlink()
        elif path.is_dir():
            shutil.rmtree(path)

    @classmethod
    def __replace_pages(cls, source, destination):
        cls.__remove_pages(destination)
        source = Path(source)
        if source.is_symlink() or not source.is_dir():
            return
        for directory, _, filenames in os.walk(source, followlinks=False):
            for filename in filenames:
                page = Path(directory, filename)
                if page.suffix == '.xhtml' and not page.is_symlink() and page.is_file():
                    target = Path(destination) / page.relative_to(source)
                    target.parent.mkdir(parents=True, exist_ok=True)
                    shutil.copy2(page, target)

    def __validate_path(self, path):
        if path is not None:
            return os.path.exists(path)
        return False

    def generate_saved_paths(self, cdb_plugin_directory):
        plugin_xhtml_dir = '%s/%s/%s' % (cdb_plugin_directory, self.plugin_name, "xhtml")
        plugin_java_dir = '%s/%s/%s' % (cdb_plugin_directory, self.plugin_name, "java")

        return (plugin_xhtml_dir, plugin_java_dir)

    def generate_deployed_paths(self, cdb_dist_path):
        plugin_xhtml_dir = '%s/%s' % (CdbPlugin.get_xhtml_plugin_path(cdb_dist_path), self.plugin_name)
        plugin_java_dir = '%s/%s' % (CdbPlugin.get_java_plugin_path(cdb_dist_path), self.plugin_name)

        return (plugin_xhtml_dir, plugin_java_dir)

    @staticmethod
    def get_xhtml_plugin_path(CDB_DIST_PATH):
        return CDB_XHTML_PLUGIN_PATH % (CDB_DIST_PATH, CDB_PORTAL_CODE_PATH)

    @staticmethod
    def get_pages_plugin_path(CDB_DIST_PATH):
        return CDB_PAGES_PLUGIN_PATH % (CDB_DIST_PATH, CDB_PORTAL_CODE_PATH)

    @staticmethod
    def get_java_plugin_path(CDB_DIST_PATH):
        return CDB_JAVA_PLUGIN_PATH % (CDB_DIST_PATH, CDB_PORTAL_CODE_PATH)
