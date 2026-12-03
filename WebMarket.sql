-- =====================================================================
--  WebMarket - database schema (fresh install)
--  Web Engineering project A.Y. 2024/2025 - specification #2
--
--  WARNING: this script DROPS the existing WebMarket database.
--  To upgrade an existing v1 database without losing data use
--  WebMarket-migration-v1-to-v2.sql instead.
--
--  The administrator account is created with the placeholder hash
--  '!bootstrap'; on first access the application forces a password
--  change (FirstStart servlet) and replaces it with a PBKDF2 hash.
-- =====================================================================

DROP DATABASE IF EXISTS WebMarket;
CREATE DATABASE WebMarket
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'website'@'localhost' IDENTIFIED BY ')s)1ntNp5C';
GRANT ALL PRIVILEGES ON WebMarket.* TO 'website'@'localhost';

USE WebMarket;

-- ---------------------------------------------------------------------
-- Users: administrator, purchasers, technicians
-- ---------------------------------------------------------------------
CREATE TABLE Users (
    userId       INTEGER PRIMARY KEY AUTO_INCREMENT,
    email        VARCHAR(255) NOT NULL,
    passwordHash VARCHAR(255) NOT NULL,
    sex          CHAR(1) NOT NULL DEFAULT 'o',
    pfp          VARCHAR(255) DEFAULT NULL,
    role         ENUM('admin','purchaser','technician') NOT NULL DEFAULT 'purchaser',
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE = InnoDB;

INSERT INTO Users (userId, email, passwordHash, sex, pfp, role)
VALUES (1, 'admin@webmarket.it', '!bootstrap', 'o', 'img/default/odef.jpg', 'admin');

-- ---------------------------------------------------------------------
-- Categories: optional tree structure (e.g. IT > Computers > Notebooks)
-- Attributes are attached to leaf categories only.
-- ---------------------------------------------------------------------
CREATE TABLE Categories (
    categoryId    INTEGER PRIMARY KEY AUTO_INCREMENT,
    title         VARCHAR(255) NOT NULL,
    superCategory INTEGER DEFAULT NULL,
    CONSTRAINT fk_categories_super
        FOREIGN KEY (superCategory) REFERENCES Categories (categoryId)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB;

INSERT INTO Categories (categoryId, title, superCategory) VALUES
    (1, 'Informatics', NULL),
    (2, 'Computers', 1),
    (3, 'Notebooks', 2),
    (4, 'Desktops', 2),
    (5, 'Furniture', NULL),
    (6, 'Office', 5),
    (7, 'Desks', 6),
    (8, 'Chairs', 6),
    (9, 'Appliances', NULL),
    (10, 'Other', NULL);

-- ---------------------------------------------------------------------
-- Attributes: a feature that can be requested for a leaf category
-- ---------------------------------------------------------------------
CREATE TABLE Attributes (
    attributeId INTEGER PRIMARY KEY AUTO_INCREMENT,
    name        VARCHAR(255) NOT NULL,
    categoryId  INTEGER NOT NULL,
    CONSTRAINT fk_attributes_category
        FOREIGN KEY (categoryId) REFERENCES Categories (categoryId)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT uq_attributes_name UNIQUE (categoryId, name)
) ENGINE = InnoDB;

INSERT INTO Attributes (name, categoryId) VALUES
    ('CPU', 3), ('RAM', 3), ('Storage', 3), ('Screen size', 3),
    ('CPU', 4), ('RAM', 4), ('Storage', 4), ('GPU', 4),
    ('Length', 7), ('Height', 7), ('Material', 7),
    ('Material', 8), ('Colour', 8),
    ('Type', 9),
    ('Description', 10);

-- ---------------------------------------------------------------------
-- Requests: the purchaser's purchase request
-- status: pending -> assigned -> awaiting_decision -> approved
--         -> ordered -> closed
--         awaiting_decision -> assigned   (proposal rejected)
-- ---------------------------------------------------------------------
CREATE TABLE Requests (
    requestId    INTEGER PRIMARY KEY AUTO_INCREMENT,
    createdBy    INTEGER NOT NULL,
    managedBy    INTEGER DEFAULT NULL,
    categoryId   INTEGER NOT NULL,
    note         TEXT DEFAULT NULL,
    status       ENUM('pending','assigned','awaiting_decision','approved','ordered','closed')
                 NOT NULL DEFAULT 'pending',
    outcome      ENUM('accepted','non_compliant','not_working') DEFAULT NULL,
    outcomeNote  TEXT DEFAULT NULL,
    creationTime DATETIME NOT NULL,
    updateTime   DATETIME NOT NULL,
    orderTime    DATETIME DEFAULT NULL,
    closureTime  DATETIME DEFAULT NULL,
    version      INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT fk_requests_creator
        FOREIGN KEY (createdBy) REFERENCES Users (userId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_requests_manager
        FOREIGN KEY (managedBy) REFERENCES Users (userId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_requests_category
        FOREIGN KEY (categoryId) REFERENCES Categories (categoryId)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_requests_creator (createdBy, status),
    INDEX idx_requests_manager (managedBy, status),
    INDEX idx_requests_status (status)
) ENGINE = InnoDB;

-- Requested feature values; a NULL value means "indifferent".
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

-- ---------------------------------------------------------------------
-- Proposals: the product found by the technician in charge.
-- A new row is created for every revision, so the rejection history is
-- preserved (spiral process of points 2-3 of the specification).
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

-- ---------------------------------------------------------------------
-- Notifications: in-application notifications shown in the dashboards
-- (e-mails are sent in addition, when SMTP is configured)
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
