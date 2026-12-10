
package com.shopkart.controller;

import com.shopkart.service.ReportService;
import com.shopkart.service.ReportExportService;
import com.shopkart.security.PermissionService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/admin/reports")
public class AdminReportController {

    private final ReportService reports;

    private final ReportExportService exporter;

    private final PermissionService permissions;


    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public AdminReportController(
            ReportService reports,
            ReportExportService exporter,
            PermissionService permissions
    ) {

        this.reports = reports;
        this.exporter = exporter;
        this.permissions = permissions;
    }


    // =====================================================
    // 2. SALES AND REVENUE SUMMARY
    // =====================================================

    @GetMapping("/summary")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'REPORT_READ'
            )
            """)
    public Map<String, Object> summary(

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate from,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate to
    ) {

        return reports.summary(from, to);
    }


    // =====================================================
    // 3. GET REPORT BY TYPE
    // =====================================================

    @GetMapping("/{type}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'REPORT_READ'
            )
            """)
    public List<Map<String, Object>> report(

            @PathVariable String type,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate from,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate to,

            Authentication authentication
    ) {

        return rows(
                type,
                from,
                to,
                authentication
        );
    }


    // =====================================================
    // 4. EXPORT REPORT
    // =====================================================

    @GetMapping("/{type}/export")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'REPORT_READ'
            )
            and
            @permissionService.has(
                authentication, 'REPORT_EXPORT'
            )
            """)
    public ResponseEntity<byte[]> export(

            @PathVariable String type,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate from,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate to,

            @RequestParam(defaultValue = "csv")
            String format,

            Authentication authentication

    ) throws IOException {

        // Normalize export format.
        String exportFormat = format
                .trim()
                .toLowerCase(Locale.ROOT);


        // Validate export format.
        if (!List.of("csv", "xlsx", "pdf")
                .contains(exportFormat)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported export format"
            );
        }


        // Fetch report data.
        List<Map<String, Object>> data = rows(
                type,
                from,
                to,
                authentication
        );

        byte[] bytes;

        String mime;

        String extension;


        // ---------------------------------------------
        // GENERATE REQUESTED FILE FORMAT
        // ---------------------------------------------

        switch (exportFormat) {

            // CSV Export
            case "csv" -> {

                bytes = exporter.csv(data);

                mime = "text/csv;charset=UTF-8";

                extension = "csv";
            }


            // Excel Export
            case "xlsx" -> {

                bytes = exporter.excel(data);

                mime = "application/vnd.openxmlformats"
                        + "-officedocument.spreadsheetml.sheet";

                extension = "xlsx";
            }


            // PDF Export
            case "pdf" -> {

                bytes = exporter.pdf(
                        "ShopKart " + type + " report",
                        data
                );

                mime = "application/pdf";

                extension = "pdf";
            }


            // Invalid Format
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported export format"
            );
        }


        // ---------------------------------------------
        // GENERATE DOWNLOAD FILE NAME
        // ---------------------------------------------

        String filename =
                "shopkart-"
                + type
                + "-"
                + from
                + "-to-"
                + to
                + "."
                + extension;


        // ---------------------------------------------
        // RETURN FILE DOWNLOAD RESPONSE
        // ---------------------------------------------

        return ResponseEntity.ok()

                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\""
                                + filename
                                + "\""
                )

                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )

                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )

                .contentType(
                        MediaType.parseMediaType(mime)
                )

                .contentLength(bytes.length)

                .body(bytes);
    }


    // =====================================================
    // 5. FETCH REPORT DATA BY TYPE
    // =====================================================

    private List<Map<String, Object>> rows(

            String type,

            LocalDate from,

            LocalDate to,

            Authentication auth
    ) {

        // ---------------------------------------------
        // ADDITIONAL GST PERMISSION VALIDATION
        // ---------------------------------------------

        if ("gst".equals(type)
                && !permissions.has(
                        auth,
                        "GST_REPORT_READ"
                )) {

            throw new AccessDeniedException(
                    "GST access denied"
            );
        }


        // ---------------------------------------------
        // SELECT REPORT TYPE
        // ---------------------------------------------

        return switch (type) {

            case "sales" ->
                    reports.sales(from, to);

            case "products" ->
                    reports.products(from, to);

            case "customers" ->
                    reports.customers(from, to);

            case "gst" ->
                    reports.gst(from, to);

            case "order-status" ->
                    reports.orderStatus(from, to);

            default ->
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid report type"
                    );
        };
    }
}
