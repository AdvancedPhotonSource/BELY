--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `resource_type` WRITE;
ALTER TABLE `resource_type` DISABLE KEYS;
ALTER TABLE `resource_type` ENABLE KEYS;
UNLOCK TABLES;
