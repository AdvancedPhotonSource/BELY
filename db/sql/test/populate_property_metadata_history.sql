--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `property_metadata_history` WRITE;
ALTER TABLE `property_metadata_history` DISABLE KEYS;
INSERT INTO `property_metadata_history` VALUES
(1,1,'docLockout','0.0'),
(2,1,'logMode','none'),
(3,1,'logLockout','0.0'),
(4,1,'showTimestamps','true');
ALTER TABLE `property_metadata_history` ENABLE KEYS;
UNLOCK TABLES;
