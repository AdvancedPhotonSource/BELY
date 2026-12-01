--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_category_item_type` WRITE;
ALTER TABLE `item_category_item_type` DISABLE KEYS;
ALTER TABLE `item_category_item_type` ENABLE KEYS;
UNLOCK TABLES;
