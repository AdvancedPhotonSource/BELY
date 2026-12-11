"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Tests for the CdbPlugin class (utilities/objects/cdb_plugin.py).
"""

import os
from utilities.objects.cdb_plugin import (
    CdbPlugin,
    CDB_PORTAL_CODE_PATH,
)


class TestGenerateSavedPaths:
    """Tests for CdbPlugin.generate_saved_paths()."""

    def test_generate_saved_paths(self, tmp_path):
        """Verifies correct path structure: {dir}/{name}/{type}."""
        plugin_dir = str(tmp_path / "plugins")
        plugin = CdbPlugin("myPlugin", plugin_dir, str(tmp_path / "dist"))

        assert plugin.xhtml_path == f"{plugin_dir}/myPlugin/xhtml"
        assert plugin.java_path == f"{plugin_dir}/myPlugin/java"
        assert plugin.pages_path == f"{plugin_dir}/myPlugin/pages"


class TestGenerateDeployedPaths:
    """Tests for CdbPlugin.generate_deployed_paths()."""

    def test_generate_deployed_paths(self, tmp_path):
        """Verifies correct deployment path patterns."""
        dist_dir = str(tmp_path / "dist")
        plugin = CdbPlugin("myPlugin", str(tmp_path / "plugins"), dist_dir)

        expected_xhtml = f"{dist_dir}/{CDB_PORTAL_CODE_PATH}/web/views/plugins/private/myPlugin"
        expected_java = f"{dist_dir}/{CDB_PORTAL_CODE_PATH}/src/java/gov/anl/aps/logr/portal/plugins/support/myPlugin"

        assert plugin.deploy_xhtml_path == expected_xhtml
        assert plugin.deploy_java_path == expected_java
        assert plugin.deploy_pages_path == f"{dist_dir}/{CDB_PORTAL_CODE_PATH}/web/views/plugins/pages/myPlugin"


class TestStaticPathMethods:
    """Tests for static path generation methods."""

    def test_get_xhtml_plugin_path(self):
        result = CdbPlugin.get_xhtml_plugin_path("/opt/dist")
        assert result == f"/opt/dist/{CDB_PORTAL_CODE_PATH}/web/views/plugins/private"

    def test_get_java_plugin_path(self):
        result = CdbPlugin.get_java_plugin_path("/opt/dist")
        assert result == f"/opt/dist/{CDB_PORTAL_CODE_PATH}/src/java/gov/anl/aps/logr/portal/plugins/support"


class TestHasMethods:
    """Tests for has_xhtml(), has_java() path checks."""

    def test_has_methods_with_nonexistent_paths(self, tmp_path):
        """has_xhtml() etc. return False for nonexistent paths."""
        plugin = CdbPlugin("missing", str(tmp_path / "nonexistent"), str(tmp_path / "dist"))
        assert plugin.has_xhtml() is False
        assert plugin.has_java() is False

    def test_has_methods_with_existing_paths(self, tmp_path):
        """has_xhtml() etc. return True when directories exist."""
        plugin_dir = tmp_path / "plugins"
        os.makedirs(plugin_dir / "myPlugin" / "xhtml")
        os.makedirs(plugin_dir / "myPlugin" / "java")

        plugin = CdbPlugin("myPlugin", str(plugin_dir), str(tmp_path / "dist"))
        assert plugin.has_xhtml() is True
        assert plugin.has_java() is True

    def test_has_deployed_methods_with_nonexistent_paths(self, tmp_path):
        """has_deployed_xhtml() etc. return False for nonexistent paths."""
        plugin = CdbPlugin("missing", str(tmp_path / "plugins"), str(tmp_path / "dist"))
        assert plugin.has_deployed_xhtml() is False
        assert plugin.has_deployed_java() is False
        assert plugin.has_deployed_pages() is False


def test_pages_lifecycle(tmp_path, monkeypatch, capsys):
    from pathlib import Path
    from utilities import plugin_manager as manager_module

    dist = tmp_path / "dist"
    stored = tmp_path / "stored"
    plugin = CdbPlugin("myPlugin", stored, dist)
    source = Path(plugin.pages_path)
    deployed = Path(plugin.deploy_pages_path)
    source.mkdir(parents=True)
    (source / "create.xhtml").write_text("create")
    (source / "list.xhtml").write_text("list")
    (source / "other.txt").write_text("not a page")
    (source / "linked.xhtml").symlink_to(source / "create.xhtml")
    (source / "linked-dir").symlink_to(source, target_is_directory=True)

    plugin.copy_plugin_to_distribution()
    assert plugin.has_deployed_pages()
    assert {p.name for p in deployed.iterdir()} == {"create.xhtml", "list.xhtml"}
    (source / "list.xhtml").unlink()
    plugin.copy_plugin_to_distribution()
    assert not (deployed / "list.xhtml").exists()

    restored = tmp_path / "restored"
    prefixes = {
        "LOGR_DIST_DIRECTORY": dist,
        "LOGR_DIST_PLUGIN_DIRECTORY": restored,
        "LOGR_XHTML_PLUGIN_PATH": CdbPlugin.get_xhtml_plugin_path(dist),
        "LOGR_JAVA_PLUGIN_PATH": CdbPlugin.get_java_plugin_path(dist),
        "LOGR_PAGES_PLUGIN_PATH": CdbPlugin.get_pages_plugin_path(dist),
    }
    for key, value in prefixes.items():
        monkeypatch.setattr(manager_module, key, value)
    manager = manager_module.PluginManager(use_default_storage_directory=True)
    assert [p.plugin_name for p in manager.plugins] == ["myPlugin"]
    manager.list_plugins()
    status = capsys.readouterr().out.splitlines()
    assert any(line.split()[-1:] == ["Pages*"] for line in status)
    assert any("myPlugin" in line and line.split()[-2:] == ["d", "*"] for line in status)

    manager.save_portal_plugin(0)
    assert (restored / "myPlugin/pages/create.xhtml").read_text() == "create"
    manager.plugins[0].remove_plugin_from_distribution()
    assert not deployed.exists()


def test_example_logbook_views_deploy_together(plugins_dir, tmp_path):
    from pathlib import Path
    from xml.etree import ElementTree

    plugin = CdbPlugin("exampleLogbookCreate", plugins_dir, tmp_path / "dist")
    plugin.copy_plugin_to_distribution()
    pages = Path(plugin.deploy_pages_path)
    fragments = Path(plugin.deploy_xhtml_path)
    assert (pages / "create.xhtml").is_file()
    list_view = ElementTree.parse(pages / "list.xhtml")
    include_paths = {
        element.attrib["name"]: element[0].attrib["src"]
        for element in list_view.findall("{jakarta.faces.facelets}define")
    }
    private_root = "/views/plugins/private/exampleLogbookCreate/"
    for slot in ("listAddButton", "treeListAddButton"):
        assert include_paths[slot].startswith(private_root)
        assert (fragments / include_paths[slot].removeprefix(private_root)).is_file()
