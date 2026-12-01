--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `connector_type` WRITE;
ALTER TABLE `connector_type` DISABLE KEYS;
ALTER TABLE `connector_type` ENABLE KEYS;
UNLOCK TABLES;
