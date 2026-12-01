--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `source` WRITE;
ALTER TABLE `source` DISABLE KEYS;
ALTER TABLE `source` ENABLE KEYS;
UNLOCK TABLES;
