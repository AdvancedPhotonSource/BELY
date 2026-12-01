--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_connector` WRITE;
ALTER TABLE `item_connector` DISABLE KEYS;
ALTER TABLE `item_connector` ENABLE KEYS;
UNLOCK TABLES;
