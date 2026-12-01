--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `connector_property` WRITE;
ALTER TABLE `connector_property` DISABLE KEYS;
ALTER TABLE `connector_property` ENABLE KEYS;
UNLOCK TABLES;
