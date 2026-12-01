--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `attachment` WRITE;
ALTER TABLE `attachment` DISABLE KEYS;
ALTER TABLE `attachment` ENABLE KEYS;
UNLOCK TABLES;
