
-- =========================================================
-- PHASE 10: GST REPORTING
-- =========================================================

CREATE TABLE IF NOT EXISTS gst_report_entries (

    -- Primary Key
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    -- Order Reference
    order_id BIGINT NOT NULL,

    -- Document Information
    document_number VARCHAR(100) NOT NULL,
    line_number INT NOT NULL,
    document_type VARCHAR(20) NOT NULL,
    document_date DATE NOT NULL,

    -- GST Information
    hsn_code VARCHAR(20),
    place_of_supply VARCHAR(50) NOT NULL,
    gst_rate DECIMAL(5, 2) NOT NULL,

    -- Financial Information
    taxable_value DECIMAL(12, 2) NOT NULL,
    cgst DECIMAL(12, 2) NOT NULL DEFAULT 0,
    sgst DECIMAL(12, 2) NOT NULL DEFAULT 0,
    igst DECIMAL(12, 2) NOT NULL DEFAULT 0,

    -- Foreign Key
    FOREIGN KEY (order_id)
        REFERENCES orders(id),

    -- Unique Document Line
    UNIQUE (
        document_type,
        document_number,
        line_number
    ),

    -- Reporting Index
    INDEX idx_gst_document_date (
        document_date
    ),

    -- Document Type Validation
    CHECK (
        document_type IN (
            'INVOICE',
            'CREDIT_NOTE'
        )
    )
);

-- =========================================================
-- END OF GST REPORTING MIGRATION
-- =========================================================
