--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_source` WRITE;
ALTER TABLE `item_source` DISABLE KEYS;
ALTER TABLE `item_source` ENABLE KEYS;
UNLOCK TABLES;
