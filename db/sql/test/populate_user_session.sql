--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `user_session` WRITE;
ALTER TABLE `user_session` DISABLE KEYS;
INSERT INTO `user_session` VALUES
(1,1,'0:0:0:0:0:0:0:1','2026-12-08 12:50:11','Oq37YqY-AKrY8variEPnUJgbs176eYxV'),
(2,1,'127.0.0.1','2026-12-08 13:11:58','VEIGspu9CA79bBDEXZVCvboJy-lBbjdy');
ALTER TABLE `user_session` ENABLE KEYS;
UNLOCK TABLES;
