-- =====================================================================
--  Pharmacy Stock with Expiry-First Dispensing (FEFO)  -  MySQL 8
--  The Java app runs this file by itself the first time it starts
--  (see Setup.java). You can also run it in MySQL Workbench.
--  FEFO = First Expiry, First Out: the batch that expires first is sold first.
--  Expiry dates are relative to today, so the demo works on any day.
-- =====================================================================

-- Deletes the old `pharmacy_java` database if it exists (this is what makes "Reset demo data"
-- work).
DROP DATABASE IF EXISTS pharmacy_java;
-- Creates a fresh, empty database.
CREATE DATABASE pharmacy_java;
-- Selects it, so all following commands apply to it.
USE pharmacy_java;

-- Creates the `supplier` table (companies that deliver medicines).
CREATE TABLE supplier (
    -- `supplier_id`: whole number, filled automatically (1, 2, 3...), the primary key.
    supplier_id   INT AUTO_INCREMENT PRIMARY KEY,
    -- `supplier_name`: text up to 80 characters, required.
    supplier_name VARCHAR(80) NOT NULL,
    -- `phone`: text up to 15 characters, required and must be unique.
    phone         VARCHAR(15) NOT NULL UNIQUE,
    -- `city`: text up to 40 characters, required.
    city          VARCHAR(40) NOT NULL
);

-- Creates the `medicine` table (the products sold).
CREATE TABLE medicine (
    -- `medicine_id`: automatic number, primary key.
    medicine_id        INT AUTO_INCREMENT PRIMARY KEY,
    -- `medicine_name`: required and unique (no two medicines with the same name).
    medicine_name      VARCHAR(80)  NOT NULL UNIQUE,
    -- `generic_name`: the salt/composition name, required.
    generic_name       VARCHAR(80)  NOT NULL,
    -- `category`: type of medicine such as Antibiotic, required.
    category           VARCHAR(40)  NOT NULL,
    -- `unit_price`: price of one unit with 2 decimals; CHECK forces it to be above 0.
    unit_price         DECIMAL(8,2) NOT NULL CHECK (unit_price > 0),
    -- `reorder_level`: stock level below which the app shows "reorder"; default 50, cannot be
    -- negative.
    reorder_level      INT          NOT NULL DEFAULT 50 CHECK (reorder_level >= 0),
    -- `needs_prescription`: true/false; default false.
    needs_prescription BOOLEAN      NOT NULL DEFAULT FALSE
);

-- Creates the `batch` table (one delivery lot of a medicine with its own expiry date).
CREATE TABLE batch (
    -- `batch_id`: automatic number, primary key.
    batch_id      INT AUTO_INCREMENT PRIMARY KEY,
    -- `batch_no`: printed batch code, required and unique.
    batch_no      VARCHAR(20)  NOT NULL UNIQUE,
    -- `medicine_id`: which medicine this batch belongs to.
    medicine_id   INT          NOT NULL,
    -- `supplier_id`: which supplier delivered it.
    supplier_id   INT          NOT NULL,
    -- `mfg_date`: manufacturing date.
    mfg_date      DATE         NOT NULL,
    -- `expiry_date`: the date FEFO uses to decide what to sell first.
    expiry_date   DATE         NOT NULL,
    -- `qty_received`: units delivered, must be above 0.
    qty_received  INT          NOT NULL CHECK (qty_received > 0),
    -- `qty_available`: units still in stock, cannot be negative (this blocks negative stock).
    qty_available INT          NOT NULL CHECK (qty_available >= 0),
    -- `cost_price`: purchase price per unit, must be above 0.
    cost_price    DECIMAL(8,2) NOT NULL CHECK (cost_price > 0),
    -- Rule: expiry date must be after the manufacturing date.
    CONSTRAINT chk_dates CHECK (expiry_date > mfg_date),
    -- Rule: available units can never be more than received units.
    CONSTRAINT chk_qty   CHECK (qty_available <= qty_received),
    -- Foreign key: `medicine_id` must exist in the medicine table.
    FOREIGN KEY (medicine_id) REFERENCES medicine(medicine_id),
    -- Foreign key: `supplier_id` must exist in the supplier table.
    FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id)
);

-- Creates the `customer` table.
CREATE TABLE customer (
    -- `customer_id`: automatic number, primary key.
    customer_id   INT AUTO_INCREMENT PRIMARY KEY,
    -- `customer_name`: required.
    customer_name VARCHAR(60) NOT NULL,
    -- `phone`: required and unique.
    phone         VARCHAR(15) NOT NULL UNIQUE
);

-- Creates the `sale` table (one row per bill).
CREATE TABLE sale (
    -- `sale_id`: automatic bill number, primary key.
    sale_id      INT AUTO_INCREMENT PRIMARY KEY,
    -- `customer_id`: who bought.
    customer_id  INT           NOT NULL,
    -- `sale_date`: today's date by default.
    sale_date    DATE          NOT NULL DEFAULT (CURRENT_DATE),
    -- `total_amount`: bill total, starts at 0 and is updated by DispenseServlet.
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    -- Foreign key: the customer must exist.
    FOREIGN KEY (customer_id) REFERENCES customer(customer_id)
);

-- Creates the `sale_item` table (one row per batch used in a bill).
CREATE TABLE sale_item (
    -- `sale_item_id`: automatic number, primary key.
    sale_item_id INT AUTO_INCREMENT PRIMARY KEY,
    -- `sale_id`: which bill this line belongs to.
    sale_id      INT          NOT NULL,
    -- `batch_id`: which batch the units came from (shows FEFO splitting).
    batch_id     INT          NOT NULL,
    -- `quantity`: units sold from that batch, must be above 0.
    quantity     INT          NOT NULL CHECK (quantity > 0),
    -- `unit_price`: price per unit at the time of sale.
    unit_price   DECIMAL(8,2) NOT NULL,
    -- Foreign key: the sale must exist.
    FOREIGN KEY (sale_id)  REFERENCES sale(sale_id),
    -- Foreign key: the batch must exist.
    FOREIGN KEY (batch_id) REFERENCES batch(batch_id)
);

-- Inserts demo suppliers; this line names the table and columns and starts the values.
INSERT INTO supplier (supplier_name, phone, city) VALUES
-- Supplier 1: Himalaya Pharma Distributors, Dehradun.
('Himalaya Pharma Distributors', '9837011111', 'Dehradun'),
-- Supplier 2: Doon Medical Agency, Dehradun.
('Doon Medical Agency',          '9837022222', 'Dehradun'),
-- Supplier 3: Sun Health Wholesale, Haridwar.
('Sun Health Wholesale',         '9412033333', 'Haridwar'),
-- Supplier 4: Ganga Life Sciences, Rishikesh (the `;` ends the command).
('Ganga Life Sciences',          '9412044444', 'Rishikesh');

-- Inserts demo medicines; this line names the table and columns.
INSERT INTO medicine (medicine_name, generic_name, category, unit_price, reorder_level, needs_prescription) VALUES
-- Dolo 650, paracetamol, painkiller, price 2.20, reorder at 100, no prescription.
('Dolo 650',      'Paracetamol 650 mg',        'Analgesic',        2.20, 100, FALSE),
-- Azithral 500, antibiotic, price 23.50, reorder at 30, needs a prescription.
('Azithral 500',  'Azithromycin 500 mg',       'Antibiotic',      23.50,  30, TRUE),
-- Pan 40, antacid, price 9.80, reorder at 60, no prescription.
('Pan 40',        'Pantoprazole 40 mg',        'Antacid',          9.80,  60, FALSE),
-- Cetzine 10, antihistamine, price 1.90, reorder at 80, no prescription.
('Cetzine 10',    'Cetirizine 10 mg',          'Antihistamine',    1.90,  80, FALSE),
-- Glycomet 500, antidiabetic, price 3.40, reorder at 60, needs a prescription.
('Glycomet 500',  'Metformin 500 mg',          'Antidiabetic',     3.40,  60, TRUE),
-- Augmentin 625, antibiotic, price 20.00, reorder at 30, needs a prescription.
('Augmentin 625', 'Amoxicillin + Clavulanate', 'Antibiotic',      20.00,  30, TRUE),
-- ORS Electral, rehydration salts, price 21.00, reorder at 40, no prescription.
('ORS Electral',  'Oral Rehydration Salts',    'Rehydration',     21.00,  40, FALSE),
-- Telma 40, antihypertensive, price 7.60, reorder at 50, needs a prescription (`;` ends the
-- command).
('Telma 40',      'Telmisartan 40 mg',         'Antihypertensive', 7.60,  50, TRUE);

-- Inserts demo batches; this line names the table and columns.
INSERT INTO batch (batch_no, medicine_id, supplier_id, mfg_date, expiry_date, qty_received, qty_available, cost_price) VALUES
-- Dolo batch DL-A101: expires in 20 days (expiring soon), 60 units.
('DL-A101', 1, 1, CURDATE() - INTERVAL 20 MONTH, CURDATE() + INTERVAL 20 DAY,    60,  60,  1.60),
-- Dolo batch DL-B202: expires in 5 months, 100 units.
('DL-B202', 1, 2, CURDATE() - INTERVAL 10 MONTH, CURDATE() + INTERVAL 5 MONTH,  100, 100,  1.55),
-- Dolo batch DL-C303: expires in 18 months, 150 units.
('DL-C303', 1, 3, CURDATE() - INTERVAL 2 MONTH,  CURDATE() + INTERVAL 18 MONTH, 150, 150,  1.50),
-- Dolo batch DL-X009: already expired 10 days ago, 40 units (never sold, can be written off).
('DL-X009', 1, 1, CURDATE() - INTERVAL 26 MONTH, CURDATE() - INTERVAL 10 DAY,    40,  40,  1.60),
-- Azithral batch AZ-1001: expires in 25 days, 20 units.
('AZ-1001', 2, 2, CURDATE() - INTERVAL 8 MONTH,  CURDATE() + INTERVAL 25 DAY,    20,  20, 17.00),
-- Azithral batch AZ-1002: expires in 23 months, 50 units.
('AZ-1002', 2, 4, CURDATE() - INTERVAL 1 MONTH,  CURDATE() + INTERVAL 23 MONTH,  50,  50, 16.50),
-- Pan batch PN-2201: expires in 12 months, 90 units.
('PN-2201', 3, 3, CURDATE() - INTERVAL 6 MONTH,  CURDATE() + INTERVAL 12 MONTH,  90,  90,  6.90),
-- Pan batch PN-2202: expired 3 days ago, 30 units.
('PN-2202', 3, 1, CURDATE() - INTERVAL 22 MONTH, CURDATE() - INTERVAL 3 DAY,     30,  30,  7.10),
-- Cetzine batch CT-3301: expires in 12 days, 70 units.
('CT-3301', 4, 4, CURDATE() - INTERVAL 15 MONTH, CURDATE() + INTERVAL 12 DAY,    70,  70,  1.20),
-- Cetzine batch CT-3302: expires in 20 months, 120 units.
('CT-3302', 4, 2, CURDATE() - INTERVAL 3 MONTH,  CURDATE() + INTERVAL 20 MONTH, 120, 120,  1.15),
-- Glycomet batch GM-4401: expires in 14 months, 40 units.
('GM-4401', 5, 1, CURDATE() - INTERVAL 5 MONTH,  CURDATE() + INTERVAL 14 MONTH,  40,  40,  2.30),
-- Augmentin batch AG-5501: expires in 8 months, 25 units.
('AG-5501', 6, 3, CURDATE() - INTERVAL 4 MONTH,  CURDATE() + INTERVAL 8 MONTH,   25,  25, 14.80),
-- Augmentin batch AG-5502: expires in 28 days, 15 units.
('AG-5502', 6, 4, CURDATE() - INTERVAL 18 MONTH, CURDATE() + INTERVAL 28 DAY,    15,  15, 15.20),
-- ORS batch OR-6601: expires in 10 months, 60 units.
('OR-6601', 7, 2, CURDATE() - INTERVAL 7 MONTH,  CURDATE() + INTERVAL 10 MONTH,  60,  60, 15.00),
-- Telma batch TL-7701: expires in 9 months, 80 units (`;` ends the command).
('TL-7701', 8, 4, CURDATE() - INTERVAL 9 MONTH,  CURDATE() + INTERVAL 9 MONTH,   80,  80,  5.40);

-- Inserts demo customers; this line names the table and columns.
INSERT INTO customer (customer_name, phone) VALUES
-- Customer 1: Aarav Sharma.
('Aarav Sharma', '9000000001'),
-- Customer 2: Priya Negi.
('Priya Negi',   '9000000002'),
-- Customer 3: Rohit Rawat.
('Rohit Rawat',  '9000000003'),
-- Customer 4: Sneha Bisht (`;` ends the command).
('Sneha Bisht',  '9000000004');
