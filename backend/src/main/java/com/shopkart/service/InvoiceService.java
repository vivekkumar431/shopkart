package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;

@Service
public class InvoiceService {
    private final CatalogRepository repo;
    private final ObjectMapper mapper;
    @Value("${app.invoice.seller-name}")
    private String sellerName;
    @Value("${app.invoice.seller-address:}")
    private String sellerAddress;
    @Value("${app.invoice.seller-gstin:}")
    private String gstin;

    public InvoiceService(
            CatalogRepository repo,
            ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Transactional
    public byte[] generate(long userId,
            long orderId) throws IOException {
        var order = repo.one("""
                SELECT * FROM orders
                WHERE id = ? AND user_id = ?
                FOR UPDATE
                """, orderId, userId);
        var existing = repo.list("""
                SELECT * FROM invoices
                WHERE order_id = ?
                """, orderId);
        if (existing.isEmpty()) {
            if ("CANCELLED".equals(
                    order.get("order_status"))) {
                throw ShoppingService.conflict(
                        "Invoice unavailable for cancelled order");
            }
            if (!Set.of(
                    "SHIPPED",
                    "OUT_FOR_DELIVERY",
                    "DELIVERED").contains(order.get("order_status"))) {
                throw ShoppingService.conflict(
                        "Invoice available after shipment");
            }
            var snapshot = Map.of(
                    "sellerName", sellerName, "sellerAddress", sellerAddress,
                    "sellerGstin", gstin,
                    "order", order,
                    "items", repo.list("""
                            SELECT * FROM order_items
                            WHERE order_id = ?
                            ORDER BY id
                            """, orderId));
            String number = "SK-" + orderId;
            repo.update("""
                    INSERT INTO invoices(
                    order_id,
                    invoice_number,
                    invoice_snapshot
                    )
                    VALUES (?, ?, ?)
                    """,
                    orderId,
                    number,
                    mapper.writeValueAsString(snapshot));
        }
        var invoice = repo.one("""
                SELECT * FROM invoices
                WHERE order_id = ?
                """, orderId);
        JsonNode snapshot = mapper.readTree(
                invoice.get("invoice_snapshot").toString());
        return render(
                invoice.get("invoice_number").toString(),
                invoice.get("issued_at").toString(),
                snapshot);
    }

    private byte[] render(
            String number,
            String date,
            JsonNode snapshot) throws IOException {
        List<String> lines = new ArrayList<>();
        JsonNode order = snapshot.path("order");
        lines.add("SHOPKART");
        lines.add("ORDER INVOICE - DEVELOPMENT COPY");
        lines.add("Invoice: " + number);
        lines.add("Date: " + date);
        lines.add("");
        lines.add("Seller: "
                + snapshot.path("sellerName").asText());
        lines.add("Address: "
                + snapshot.path("sellerAddress").asText());
        lines.add("GSTIN: "
                + snapshot.path("sellerGstin").asText());
        lines.add("Order: "
                + order.path("order_number").asText());
        lines.add("");
        lines.add("Billing address:");
        JsonNode address = order.path(
                "billing_address_json");
        if (address.isTextual()) {
            address = mapper.readTree(
                    address.asText());
        }
        if (address.isObject()) {
            var fields = address.fields();
            while (fields.hasNext()) {
                var field = fields.next();
                if (field.getValue().isValueNode()) {
                    lines.add(
                            field.getKey() + ": "
                                    + field.getValue().asText());
                }
            }
        }
        lines.add("");
        lines.add("PRODUCT DETAILS");
        lines.add("--------------------------------");
        for (JsonNode item : snapshot.path("items")) {
            lines.add(
                    item.path("product_name").asText());
            lines.add(
                    "SKU: " + item.path("sku").asText()
                            + " | Qty: "
                            + item.path("quantity").asText());
            lines.add(
                    "GST rate: "
                            + item.path("gst_rate").asText()
                            + "% | GST: INR "
                            + item.path("gst_amount").asText());
            lines.add(
                    "Total: INR "
                            + item.path("line_total").asText());
            lines.add("");
        }
        lines.add("Subtotal: INR "
                + order.path("subtotal").asText());
        lines.add("Discount: INR "
                + order.path("discount").asText());
        lines.add("GST included: INR "
                + order.path("gst_amount").asText());
        lines.add("Shipping: INR "
                + order.path("shipping_charge").asText());
        lines.add("Grand Total: INR "
                + order.path("total_amount").asText());
        lines.add("");
        lines.add("Thank you for shopping with ShopKart.");
        lines.add("Not a statutory GST tax invoice.");
        List<String> wrapped = new ArrayList<>();
        for (String line : lines) {
            String safe = line.replaceAll(
                    "[^\\x20-\\x7E]", "?");
            if (safe.isEmpty()) {
                wrapped.add("");
                continue;
            }
            for (int i = 0; i < safe.length(); i += 85) {
                wrapped.add(safe.substring(
                        i,
                        Math.min(i + 85, safe.length())));
            }
        }
        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDFont font = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA);
            for (int start = 0; start < wrapped.size(); start += 45) {
                PDPage page = new PDPage(
                        PDRectangle.A4);
                document.addPage(page);
                try (PDPageContentStream stream = new PDPageContentStream(
                        document, page)) {
                    stream.beginText();
                    stream.setFont(font, 10);
                    stream.setLeading(16);
                    stream.newLineAtOffset(45, 790);
                    for (int i = start; i < Math.min(
                            start + 45, wrapped.size()); i++) {
                        stream.showText(wrapped.get(i));
                        stream.newLine();
                    }
                    stream.endText();
                }
            }
            document.save(output);
            return output.toByteArray();
        }
    }
}
