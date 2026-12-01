--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_resource` WRITE;
ALTER TABLE `item_resource` DISABLE KEYS;
ALTER TABLE `item_resource` ENABLE KEYS;
UNLOCK TABLES;
