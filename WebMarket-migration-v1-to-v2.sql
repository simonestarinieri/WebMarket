-- =====================================================================
--  WebMarket - migration from schema v1 (A.Y. 2024/25 first release)
--                              to schema v2
--
--  Non-destructive: existing users, categories, attributes, requests and
--  the proposals already inserted by the technicians are preserved.
--
--  Usage:  mysql -u website -p WebMarket < WebMarket-migration-v1-to-v2.sql
--  (a dump of the v1 database is kept in backup/)
--
--  Mapping of the old free-text status values:
--    pending               -> pending
--    managed               -> assigned
--    waiting for approval  -> awaiting_decision
--    accepted              -> approved
--    shipping              -> ordered
--    rejected              -> assigned   (the proposal row is 'rejected')
--    completed             -> closed     (outcome assumed 'accepted',
--                                         v1 did not record it)
-- =====================================================================

USE WebMarket;

SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- 1. Users: three booleans -> a single role
-- ---------------------------------------------------------------------
ALTER TABLE Users
    ADD COLUMN role ENUM('admin','purchaser','technician') NOT NULL DEFAULT 'purchaser' AFTER pfp;

UPDATE Users SET role = 'admin'      WHERE isAdmin = TRUE;
UPDATE Users SET role = 'technician' WHERE isTechnician = TRUE AND isAdmin = FALSE;
UPDATE Users SET role = 'purchaser'  WHERE isCustomer = TRUE AND isAdmin = FALSE AND isTechnician = FALSE;

ALTER TABLE Users
    DROP COLUMN isCustomer,
    DROP COLUMN isTechnician,
    DROP COLUMN isAdmin;

ALTER TABLE Users CHANGE COLUMN password passwordHash VARCHAR(255) NOT NULL;
ALTER TABLE Users MODIFY COLUMN sex CHAR(1) NOT NULL DEFAULT 'o';
ALTER TABLE Users ADD CONSTRAINT uq_users_email UNIQUE (email);

-- ---------------------------------------------------------------------
-- 2. Attributes: many-to-many with Categories -> single owning category
--    (when an attribute was shared, the lowest category id is kept)
-- ---------------------------------------------------------------------
ALTER TABLE Attributes ADD COLUMN categoryId INTEGER DEFAULT NULL AFTER name;

UPDATE Attributes a
JOIN (
    SELECT attributeId, MIN(categoryId) AS categoryId
    FROM joinTable
    GROUP BY attributeId
) j ON j.attributeId = a.attributeId
SET a.categoryId = j.categoryId;

-- attributes not linked to any category are attached to 'Other'
UPDATE Attributes SET categoryId = 10 WHERE categoryId IS NULL;

ALTER TABLE Attributes
    MODIFY COLUMN categoryId INTEGER NOT NULL,
    ADD CONSTRAINT fk_attributes_category
        FOREIGN KEY (categoryId) REFERENCES Categories (categoryId)
        ON DELETE CASCADE ON UPDATE CASCADE,
    ADD INDEX idx_attributes_category (categoryId);

-- ---------------------------------------------------------------------
-- 3. Proposals: extracted from the Products rows filled by technicians
-- ---------------------------------------------------------------------
CREATE TABLE Proposals (
    proposalId      INTEGER PRIMARY KEY AUTO_INCREMENT,
    requestId       INTEGER NOT NULL,
    revision        INTEGER NOT NULL DEFAULT 1,
    producer        VARCHAR(255) NOT NULL,
    productName     VARCHAR(255) NOT NULL,
    productCode     VARCHAR(255) NOT NULL,
    price           DECIMAL(10,2) NOT NULL,
    url             VARCHAR(512) NOT NULL,
    description     TEXT DEFAULT NULL,
    notes           TEXT DEFAULT NULL,
    createdBy       INTEGER NOT NULL,
    creationTime    DATETIME NOT NULL,
    status          ENUM('submitted','accepted','rejected') NOT NULL DEFAULT 'submitted',
    rejectionReason TEXT DEFAULT NULL,
    decisionTime    DATETIME DEFAULT NULL,
    CONSTRAINT fk_proposals_request
        FOREIGN KEY (requestId) REFERENCES Requests (requestId)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_proposals_author
        FOREIGN KEY (createdBy) REFERENCES Users (userId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uq_proposals_revision UNIQUE (requestId, revision),
    INDEX idx_proposals_request (requestId, status)
) ENGINE = InnoDB;

INSERT INTO Proposals
    (requestId, revision, producer, productName, productCode, price, url,
     description, notes, createdBy, creationTime, status, rejectionReason, decisionTime)
SELECT r.requestId,
       1,
       COALESCE(NULLIF(TRIM(p.producer), ''), 'unknown'),
       p.productName,
       COALESCE(NULLIF(TRIM(p.productCode), ''), 'n/a'),
       COALESCE(p.price, 0),
       COALESCE(NULLIF(TRIM(p.externalLink), ''), 'about:blank'),
       p.description,
       p.notes,
       COALESCE(r.managedBy, r.createdBy),
       r.creationTime,
       CASE
           WHEN r.status IN ('accepted','shipping','completed') THEN 'accepted'
           WHEN r.status = 'rejected' THEN 'rejected'
           ELSE 'submitted'
       END,
       NULL,
       CASE
           WHEN r.status IN ('accepted','shipping','completed') THEN r.creationTime
           ELSE NULL
       END
FROM Requests r
JOIN Products p ON p.productId = r.relativeTo
WHERE p.productName IS NOT NULL AND p.productName <> '';

-- ---------------------------------------------------------------------
-- 4. RequestAttributes: the values entered by the purchasers
--    (the old AttributeValues rows linked to the request's product)
-- ---------------------------------------------------------------------
CREATE TABLE RequestAttributes (
    requestAttributeId INTEGER PRIMARY KEY AUTO_INCREMENT,
    requestId          INTEGER NOT NULL,
    attributeId        INTEGER NOT NULL,
    value              VARCHAR(255) DEFAULT NULL,
    CONSTRAINT fk_requestattributes_request
        FOREIGN KEY (requestId) REFERENCES Requests (requestId)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_requestattributes_attribute
        FOREIGN KEY (attributeId) REFERENCES Attributes (attributeId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uq_requestattributes UNIQUE (requestId, attributeId)
) ENGINE = InnoDB;

INSERT INTO RequestAttributes (requestId, attributeId, value)
SELECT r.requestId, av.attributeId, NULLIF(TRIM(av.value), '')
FROM Requests r
JOIN AttributeValues av ON av.belongsTo = r.relativeTo
ON DUPLICATE KEY UPDATE value = VALUES(value);

-- ---------------------------------------------------------------------
-- 5. Notifications (new, empty)
-- ---------------------------------------------------------------------
CREATE TABLE Notifications (
    notificationId INTEGER PRIMARY KEY AUTO_INCREMENT,
    userId         INTEGER NOT NULL,
    requestId      INTEGER DEFAULT NULL,
    type           VARCHAR(50) NOT NULL,
    message        TEXT NOT NULL,
    creationTime   DATETIME NOT NULL,
    readTime       DATETIME DEFAULT NULL,
    CONSTRAINT fk_notifications_user
        FOREIGN KEY (userId) REFERENCES Users (userId)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_notifications_request
        FOREIGN KEY (requestId) REFERENCES Requests (requestId)
        ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_notifications_user (userId, readTime)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- 6. Requests: category, note, outcome, timestamps, version, new statuses
-- ---------------------------------------------------------------------
ALTER TABLE Requests
    ADD COLUMN categoryId INTEGER DEFAULT NULL AFTER relativeTo,
    ADD COLUMN note TEXT DEFAULT NULL AFTER categoryId,
    ADD COLUMN outcome ENUM('accepted','non_compliant','not_working') DEFAULT NULL AFTER status,
    ADD COLUMN outcomeNote TEXT DEFAULT NULL AFTER outcome,
    ADD COLUMN updateTime DATETIME DEFAULT NULL AFTER creationTime,
    ADD COLUMN orderTime DATETIME DEFAULT NULL AFTER updateTime,
    ADD COLUMN closureTime DATETIME DEFAULT NULL AFTER orderTime,
    ADD COLUMN version INTEGER NOT NULL DEFAULT 0;

UPDATE Requests r
JOIN Products p ON p.productId = r.relativeTo
SET r.categoryId = p.category;

UPDATE Requests SET updateTime = creationTime;

UPDATE Requests SET orderTime = creationTime
WHERE status IN ('shipping','completed');

UPDATE Requests SET closureTime = creationTime
WHERE status = 'completed';

UPDATE Requests SET outcome = 'accepted'
WHERE status = 'completed';

UPDATE Requests SET status = CASE status
        WHEN 'managed'              THEN 'assigned'
        WHEN 'waiting for approval' THEN 'awaiting_decision'
        WHEN 'accepted'             THEN 'approved'
        WHEN 'shipping'             THEN 'ordered'
        WHEN 'rejected'             THEN 'assigned'
        WHEN 'completed'            THEN 'closed'
        ELSE 'pending'
    END;

ALTER TABLE Requests
    MODIFY COLUMN categoryId INTEGER NOT NULL,
    MODIFY COLUMN updateTime DATETIME NOT NULL,
    MODIFY COLUMN status ENUM('pending','assigned','awaiting_decision','approved','ordered','closed')
        NOT NULL DEFAULT 'pending',
    ADD CONSTRAINT fk_requests_creator
        FOREIGN KEY (createdBy) REFERENCES Users (userId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    ADD CONSTRAINT fk_requests_manager
        FOREIGN KEY (managedBy) REFERENCES Users (userId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    ADD CONSTRAINT fk_requests_category
        FOREIGN KEY (categoryId) REFERENCES Categories (categoryId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    ADD INDEX idx_requests_creator (createdBy, status),
    ADD INDEX idx_requests_manager (managedBy, status),
    ADD INDEX idx_requests_status (status);

ALTER TABLE Requests DROP COLUMN relativeTo;

-- ---------------------------------------------------------------------
-- 7. Remove the v1 tables
-- ---------------------------------------------------------------------
DROP TABLE AttributeValues;
DROP TABLE joinTable;
DROP TABLE Products;

SET FOREIGN_KEY_CHECKS = 1;
