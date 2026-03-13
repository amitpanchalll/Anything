package com.hotel.booking.controller;

import com.hotel.booking.payload.ApiResponse;
import com.hotel.booking.payload.BillDto;
import com.hotel.booking.payload.PaymentRequest;
import com.hotel.booking.payload.ServiceChargeDto;
import com.hotel.booking.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bills")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    // US006: Get Bill for a booking (Customer/Admin)
    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<BillDto> getBillForBooking(@PathVariable Long bookingId) {
        return ResponseEntity.ok(billingService.getBillForBooking(bookingId));
    }

    // US021: Add extra service charge (Admin)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{billId}/charges")
    public ResponseEntity<ApiResponse> addServiceCharge(@PathVariable Long billId, @Valid @RequestBody ServiceChargeDto chargeRequest) {
        BillDto billDto = billingService.addServiceCharge(billId, chargeRequest);
        return ResponseEntity.ok(new ApiResponse(true, "Service charge added successfully.", billDto));
    }

    // Customer makes payment
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @PostMapping("/{billId}/pay")
    public ResponseEntity<ApiResponse> payBill(@PathVariable Long billId, @Valid @RequestBody PaymentRequest paymentRequest) {
        BillDto billDto = billingService.processPayment(billId, paymentRequest);
        return ResponseEntity.ok(new ApiResponse(true, "Payment processed successfully.", billDto));
    }

    // US007, US020: Download Invoice (PDF)
    @GetMapping("/{billId}/invoice")
    public ResponseEntity<byte[]> downloadInvoice(@PathVariable Long billId) {
        byte[] pdfBytes = billingService.generateInvoicePdf(billId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("filename", "invoice_" + billId + ".pdf");
        headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
    
    // US020: View all bills (Admin) with search and filter
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<BillDto>> getAllBills(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) com.hotel.booking.entity.PaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "dateOfIssue") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(billingService.getAllBills(search, status, page, size, sortBy, sortDir));
    }

    // US021: Manual Status Update (Admin)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{billId}/status")
    public ResponseEntity<ApiResponse> updateBillStatus(
            @PathVariable Long billId, 
            @RequestParam com.hotel.booking.entity.PaymentStatus status
    ) {
        BillDto billDto = billingService.updateBillStatus(billId, status);
        return ResponseEntity.ok(new ApiResponse(true, "Bill status updated successfully.", billDto));
    }

    // US006: View my bills (Customer)
    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/my-bills")
    public ResponseEntity<Page<BillDto>> getMyBills(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "dateOfIssue") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ResponseEntity.ok(billingService.getCustomerBills(authentication.getName(), page, size, sortBy, sortDir));
    }
}
