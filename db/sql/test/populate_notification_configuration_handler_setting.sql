--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `notification_configuration_handler_setting` WRITE;
ALTER TABLE `notification_configuration_handler_setting` DISABLE KEYS;
ALTER TABLE `notification_configuration_handler_setting` ENABLE KEYS;
UNLOCK TABLES;
