# BELY

**Prerequisites:**

In order to deploy or develop BELY, you must have some support software installed. Follow the instructions below to achieve this.

    # For red-hat based linux distribution run the following:
    yum install -y gcc libgcc zlib-devel openssl-devel openldap-devel readline-devel git make cmake sed gawk autoconf automake wget mysql mysql-libs mysql-server mysql-devel curl unzip
    # For debian based linux distributions run the following:
    apt-get install wget gcc git make cmake build-essential libcurses-ocaml-dev curl mysql-server libmysqlclient-dev openssl libssl-dev libldap2-dev libsasl2-dev sed gawk unzip

# Deployment
For detailed deployment instructions please refer to our [administrators guide](https://confluence.aps.anl.gov/display/APSUCMS/Administrator+Guide).

**Deployment Procedure:**

    # Make a new directory to hold BELY and its support directories. (replace or set DESIRED_BELY_INSTALL_DIRECTORY var with a unix directory.)
    mkdir $DESIRED_BELY_INSTALL_DIRECTORY
    cd $DESIRED_BELY_INSTALL_DIRECTORY
    # Get the distribution with the support submodule (a release zip also works; make support fetches the
    # support tag from etc/support.version).
    git clone --recurse-submodules https://github.com/AdvancedPhotonSource/BELY.git
    # Navigate inside the distribution.
    cd BELY
    # Build support needed for the application (prompts for the Payara master and admin passwords)
    make support
    # load enviornment variables with new support built.
    source setup.sh
    # Create deployment configuration
    make configuration
    # Create a clean db for the distribution
    make clean-db
    # Prepare web portal configuraiton
    make configure-web-portal
    # Configure MQTT (optional - needed for notification features)
    ./sbin/bely_create_mqtt_configuration.sh
    ./sbin/bely_configure_mqtt_service.sh
    # Deploy web portal
    make deploy-web-portal

    # All done... output of the command below should print url to the deployed portal.
    echo "https://`hostname`:8181/bely"

    # Valid SSL certificates can also be applied using the following command:
    # ./sbin/bely_update_glassfish_ssl.sh KEY_FILE CRT_FILE # NOTE, this will prompt for the master password set during the `make support` step.

**Support submodule:** the runtime installers (JDK, Payara, Ant, NetBeans) live in the shared
[cdb-bely-support](https://github.com/AdvancedPhotonSource/cdb-bely-support) repository, included at `support/`
and pinned to the tag in `etc/support.version`. In an existing clone, or after pulling a new pin, run
`git submodule update --init`. `make support` copies `support/` into `../support-<short-hostname>` and installs there.

**Payara admin password:** `make support` saves the admin password to a per-deployment file,
`$LOGR_INSTALL_DIR/etc/glassfish.admin.<short-hostname>.passwd` (owner-only), and the `make`/`sbin`
scripts pass it to `asadmin`. Nothing is stored in `~/.gfclient`, so deployments sharing a home
directory don't overwrite each other's login. To use a different location, export
`CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE` before sourcing `setup.sh` and running `make support`.

**Sharing Payara with ComponentDB:** BELY and CDB can run in one support directory and Payara `production`
domain (different context roots, same ports). Point `LOGR_SUPPORT_DIR` and
`CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE` at CDB's values before sourcing `setup.sh` (this is the
default when both checkouts share a parent directory). Running `make support` from either application
rebuilds the shared domain; redeploy and reconfigure both afterwards.

    
# Development 
For detailed development instructions please refer to our [developers guide](https://confluence.aps.anl.gov/display/APSUCMS/Developer+Guide). 

**Getting Started with development:**

    # first make a fork of this project.
    # create a desired development directory and clone into it
    mkdir $desired_dev_directory
    cd $desired_dev_directory
    git clone --recurse-submodules https://github.com/AdvancedPhotonSource/BELY.git
    cd BELY

    # Getting support software
    make support
    # Get Netbeans
    make support-netbeans

    # Load up the environment
    source setup.sh

    # Prepare Dev DB
    # mysql could be installed as part of support by running 'make support-mysql'
    # - Afterwards run `./etc/init.d/bely-mysqld start`
    # if you have mysql installed and started run...
    make clean-db

    # Start development
    make dev-config

    # Open Netbeans
    netbeans &

## Preparing Netbeans
Once netbeans is open a few steps need to be taken to prepare netbeans for BELY development.
1. Open BELY Project: File > Open Project
2. Navigate to $desired_dev_directory/BELY/src/java
3. Select LogrPortal and hit Open Project
4. Right click on LogrPortal top level under projects
5. Click "Resolve Missing Server Problem"
6. Add Server -> Payara Server
  - Installation Location: $desired_dev_directory/support-`hostname`/netbeans/payara
  - Version: 5.2022.5
  - Use the wizard's download
7. Next -> Use Default Domain Location -> Finish add server instance wizard
8. Select the Newly added "Payara Server"
9. Copy over the required mysql client to new payara server.
```sh
# cd into the $desired_dev_directory/$distribution_directory
cp src/java/LogrPortal/lib/mariadb-java-client-3.1.0.jar ../support-`hostname`/netbeans/payara/glassfish/domains/domain1/lib/
```
10. Run the project

## Automated Tests

To get started with running the API test suite the BELY app needs to be running on local machine. 

### Prereqs 

```sh 
# API requirements 
pip install -r  tools/developer_tools/python-client/test/requirements.txt
```

### Manual Test

```sh
source setup.sh
# Deploy test-db data
make test-db
# Test API 
# Navigate to python-client directory
cd tools/developer_tools/python-client/
# Optionally genreate latest version of API. 
./generatePyClient.sh http://localhost:8080/bely
# Run tests
pytest test/api_test.py
```

### Single Command Test
This will backup the db, deploy test db, run test, and restore backup. 

```sh
source setup.sh
make test
```

# Preparing a Release

```sh
source setup.sh
make prepare-release          # bumps the version everywhere and scaffolds release notes
# review the diff, then commit
make release-python-client    # publishes bely-api, bely-cli, and bely-mqtt-framework to PyPI
```

See `tools/developer_tools/python-client/README.md` for the full build/publish/conda
procedure, including TestPyPI dry runs.

# License
[Copyright (c) UChicago Argonne, LLC. All rights reserved.](https://github.com/AdvancedPhotonSource/ComponentDB/blob/master/LICENSE)
