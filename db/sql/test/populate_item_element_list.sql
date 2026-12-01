--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_element_list` WRITE;
ALTER TABLE `item_element_list` DISABLE KEYS;
ALTER TABLE `item_element_list` ENABLE KEYS;
UNLOCK TABLES;
