--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `system_log` WRITE;
ALTER TABLE `system_log` DISABLE KEYS;
INSERT INTO `system_log` VALUES
(17,4),
(18,4),
(20,4),
(21,4),
(23,4),
(24,4),
(25,4),
(26,4),
(33,3),
(34,4),
(35,4),
(36,4),
(37,4),
(38,4),
(39,4),
(40,4),
(41,4),
(43,3),
(44,3),
(45,4);
ALTER TABLE `system_log` ENABLE KEYS;
UNLOCK TABLES;
