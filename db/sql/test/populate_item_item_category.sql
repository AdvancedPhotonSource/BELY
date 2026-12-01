--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_item_category` WRITE;
ALTER TABLE `item_item_category` DISABLE KEYS;
ALTER TABLE `item_item_category` ENABLE KEYS;
UNLOCK TABLES;
