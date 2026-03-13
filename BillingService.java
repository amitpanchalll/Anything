package com.hotel.booking.service;

import com.hotel.booking.payload.BillDto;
import com.hotel.booking.payload.PaymentRequest;
import com.hotel.booking.payload.ServiceChargeDto;
import org.springframework.data.domain.Page;

public interface BillingService {

    // US006: Generate/Get Bill for a Booking
    BillDto getBillForBooking(Long bookingId);

    // US021: Add an extra Service Charge (Admin)
    BillDto addServiceCharge(Long billId, ServiceChargeDto chargeRequest);

    // Make Payment against a Bill
    BillDto processPayment(Long billId, PaymentRequest paymentRequest);

    // US007, US020: Generate Invoice PDF
    byte[] generateInvoicePdf(Long billId);

    // Admin view all bills with search and filter
    Page<BillDto> getAllBills(String search, com.hotel.booking.entity.PaymentStatus status, int page, int size, String sortBy, String sortDir);
    
    // US021: Manual Status Update (Admin)
    BillDto updateBillStatus(Long billId, com.hotel.booking.entity.PaymentStatus status);

    // Customer view their bills
    Page<BillDto> getCustomerBills(String username, int page, int size, String sortBy, String sortDir);
}
