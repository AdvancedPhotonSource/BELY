"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Regression tests for deploy-only Custom List reminders.
"""

from pathlib import Path

import pytest

from utilities import plugin_manager
from utilities.objects.cdb_plugin import CdbPlugin


HEADING = 'Post-deployment setup'


@pytest.fixture
def deployment(tmp_path, monkeypatch):
    dist = tmp_path / 'dist'
    stored = tmp_path / 'stored'
    stored.mkdir()
    java_path = Path(CdbPlugin.get_java_plugin_path(dist))
    java_path.mkdir(parents=True)
    for key, value in {
        'LOGR_DIST_DIRECTORY': dist,
        'LOGR_DIST_PLUGIN_DIRECTORY': stored,
        'LOGR_XHTML_PLUGIN_PATH': CdbPlugin.get_xhtml_plugin_path(dist),
        'LOGR_JAVA_PLUGIN_PATH': java_path,
        'LOGR_PAGES_PLUGIN_PATH': CdbPlugin.get_pages_plugin_path(dist),
        'LOGR_PLUGIN_CONFIGURATION_STORAGE_DIR_BASE': tmp_path / 'config',
    }.items():
        monkeypatch.setattr(plugin_manager, key, value)

    def add_plugin(name, page='list.xhtml'):
        plugin = CdbPlugin(name, stored, dist)
        pages = Path(plugin.pages_path)
        pages.mkdir(parents=True)
        (pages / page).write_text('<composition/>')
        return plugin

    return add_plugin


def manager():
    return plugin_manager.PluginManager('bely_test', use_default_storage_directory=True)


def deploy(manager, monkeypatch, selected=None):
    index = next((i for i, p in enumerate(manager.plugins) if p.plugin_name == selected), None)
    assert selected is None or index is not None
    monkeypatch.setattr('builtins.input', lambda prompt: '' if index is None else str(index))
    manager.prompt_deploy_plugin()


def test_single_deploy_reports_only_selected_plugin_after_status(deployment, monkeypatch, capsys):
    deployment('selected')
    deployment('other').copy_plugin_to_distribution()
    plugins = manager()
    monkeypatch.setattr(plugins.java_parser, 'update_required_configuration_for_plugins',
                        lambda _: print('Configuration complete'))
    deploy(plugins, monkeypatch, 'selected')

    out = capsys.readouterr().out
    assert out.index('Configuration complete') < out.index('Completed: result plugin list.') < out.index(HEADING)
    assert out.splitlines()[-5] == '*' * 70
    assert out.splitlines()[-3:] == [
        f'{HEADING} (database: bely_test)',
        'For any logbook type you want to enable a plugin for, open Logbook Types and set Custom List to:',
        '  plugin:selected',
    ]
    assert 'plugin:other' not in out


def test_bulk_deploy_lists_choices_only_for_plugins_with_list_views(deployment, monkeypatch, capsys):
    deployment('beta')
    deployment('alpha')
    deployment('createOnly', 'create.xhtml')
    deploy(manager(), monkeypatch)

    out = capsys.readouterr().out
    assert out.splitlines()[-2:] == ['  plugin:alpha', '  plugin:beta']
    assert 'plugin:createOnly' not in out


@pytest.mark.parametrize('name,page', [
    ('createOnly', 'create.xhtml'),
    ('invalid name', 'list.xhtml'),
    ('x' * 58, 'list.xhtml'),
])
def test_no_summary_without_usable_list_view(deployment, monkeypatch, capsys, name, page):
    deployment(name, page)
    deploy(manager(), monkeypatch)
    assert HEADING not in capsys.readouterr().out


def test_failed_deploy_omits_summary(deployment, monkeypatch, capsys):
    deployment('example')
    plugins = manager()

    def fail(_):
        raise OSError('configuration failed')

    monkeypatch.setattr(plugins.java_parser, 'update_required_configuration_for_plugins', fail)
    with pytest.raises(OSError, match='configuration failed'):
        deploy(plugins, monkeypatch)
    assert HEADING not in capsys.readouterr().out


def test_save_remove_and_regeneration_omit_summary(deployment, monkeypatch, capsys):
    deployment('example').copy_plugin_to_distribution()
    plugins = manager()
    monkeypatch.setattr('builtins.input', lambda prompt: '')
    plugins.prompt_save_plugin()
    plugins.update_auto_generated_files()
    plugins.prompt_remove_plugin()

    assert HEADING not in capsys.readouterr().out
