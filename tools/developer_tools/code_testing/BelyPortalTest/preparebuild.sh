#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

# Generates the plugin registrar the portal sources import (plugins/support is git-ignored).

set -eo pipefail

TEST_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
LOGR_ROOT=$(cd "$TEST_DIR/../../../.." && pwd)
REGISTRAR_DIR="$LOGR_ROOT/src/java/LogrPortal/src/java/gov/anl/aps/logr/portal/plugins/support"
REGISTRAR_FILE="$REGISTRAR_DIR/PluginRegistrar.java"

if [ -n "${CI:-}" ]; then
    # No plugins are installed in CI.
    mkdir -p "$REGISTRAR_DIR"
    cat > "$REGISTRAR_FILE" <<'EOF'
package gov.anl.aps.logr.portal.plugins.support;

import gov.anl.aps.logr.portal.plugins.CdbPluginManager;

public abstract class PluginRegistrar {

    public static void registerPlugins(CdbPluginManager cdbPluginManager) {
        // No plugins are installed in CI.
    }
}
EOF
elif [ -f "$REGISTRAR_FILE" ]; then
    # Keep the registrar of the locally deployed plugins (written by the plugin tools).
    echo "Using existing $REGISTRAR_FILE"
else
    source "$LOGR_ROOT/setup.sh"
    python "$LOGR_ROOT/tools/developer_tools/logr_plugins/update_plugin_generated_files.py"
fi
