--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `connector` WRITE;
ALTER TABLE `connector` DISABLE KEYS;
ALTER TABLE `connector` ENABLE KEYS;
UNLOCK TABLES;
