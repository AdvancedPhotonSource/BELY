--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_element_relationship_history` WRITE;
ALTER TABLE `item_element_relationship_history` DISABLE KEYS;
ALTER TABLE `item_element_relationship_history` ENABLE KEYS;
UNLOCK TABLES;
