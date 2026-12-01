--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_element_property` WRITE;
ALTER TABLE `item_element_property` DISABLE KEYS;
INSERT INTO `item_element_property` VALUES
(1,1),
(2,2),
(78,3),
(87,4);
ALTER TABLE `item_element_property` ENABLE KEYS;
UNLOCK TABLES;
