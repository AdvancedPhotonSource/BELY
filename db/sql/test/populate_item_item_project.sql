--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_item_project` WRITE;
ALTER TABLE `item_item_project` DISABLE KEYS;
ALTER TABLE `item_item_project` ENABLE KEYS;
UNLOCK TABLES;
