--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `list` WRITE;
ALTER TABLE `list` DISABLE KEYS;
ALTER TABLE `list` ENABLE KEYS;
UNLOCK TABLES;
