--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `resource_type_category` WRITE;
ALTER TABLE `resource_type_category` DISABLE KEYS;
ALTER TABLE `resource_type_category` ENABLE KEYS;
UNLOCK TABLES;
