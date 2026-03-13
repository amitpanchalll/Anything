package com.hotel.booking.service.impl;

import com.hotel.booking.entity.*;
import com.hotel.booking.exception.BadRequestException;
import com.hotel.booking.exception.ResourceNotFoundException;
import com.hotel.booking.payload.BillDto;
import com.hotel.booking.payload.PaymentRequest;
import com.hotel.booking.payload.ServiceChargeDto;
import com.hotel.booking.repository.BillRepository;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.ServiceChargeRepository;
import com.hotel.booking.service.BillingService;
import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BillingServiceImpl implements BillingService {

    private final BillRepository billRepository;
    private final BookingRepository bookingRepository;
    private final ServiceChargeRepository serviceChargeRepository;

    public BillingServiceImpl(BillRepository billRepository, BookingRepository bookingRepository, ServiceChargeRepository serviceChargeRepository) {
        this.billRepository = billRepository;
        this.bookingRepository = bookingRepository;
        this.serviceChargeRepository = serviceChargeRepository;
    }

    @Override
    public BillDto getBillForBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        // Check if bill already exists, if not, generate a fresh one
        Bill bill = billRepository.findByBookingId(bookingId)
                .orElseGet(() -> createNewBill(booking));

        return mapToDto(bill);
    }

    private Bill createNewBill(Booking booking) {
        Bill bill = new Bill();
        bill.setCustomer(booking.getCustomer());
        bill.setBooking(booking);
        bill.setRoomCharges(booking.getTotalAmount());
        bill.setServiceCharges(BigDecimal.ZERO);
        
        // Simple 10% tax calculation for now
        BigDecimal tax = booking.getTotalAmount().multiply(new BigDecimal("0.10"));
        bill.setTaxes(tax);
        bill.setDiscounts(BigDecimal.ZERO);
        bill.setTotalAmount(booking.getTotalAmount().add(tax));
        bill.setPaymentStatus(PaymentStatus.PENDING);
        bill.setDateOfIssue(LocalDateTime.now());

        return billRepository.save(bill);
    }

    @Override
    public BillDto addServiceCharge(Long billId, ServiceChargeDto chargeRequest) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("Cannot add charges to a fully paid bill.");
        }

        ServiceCharge serviceCharge = new ServiceCharge();
        serviceCharge.setDescription(chargeRequest.getServiceName());
        serviceCharge.setUnitPrice(chargeRequest.getAmount());
        serviceCharge.setQuantity(1);
        serviceCharge.setServiceDateAndTime(LocalDateTime.now());
        serviceCharge.setBill(bill);
        serviceChargeRepository.save(serviceCharge);

        // Update bill totals
        BigDecimal newServiceTotal = bill.getServiceCharges().add(chargeRequest.getAmount());
        bill.setServiceCharges(newServiceTotal);
        
        // Recalculate tax (10% on room + service)
        BigDecimal newTax = (bill.getRoomCharges().add(newServiceTotal)).multiply(new BigDecimal("0.10"));
        bill.setTaxes(newTax);
        
        BigDecimal newTotal = bill.getRoomCharges().add(newServiceTotal).add(newTax).subtract(bill.getDiscounts());
        bill.setTotalAmount(newTotal);

        Bill updatedBill = billRepository.save(bill);
        return mapToDto(updatedBill);
    }

    @Override
    public BillDto processPayment(Long billId, PaymentRequest paymentRequest) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("Bill is already fully paid.");
        }

        // Extremely simplified payment logic. 
        // We assume they just pay what matches. If someone wants to do partial, they could, 
        // but for TCS project let's assume they mostly pay full amount.
        if (paymentRequest.getAmount().compareTo(bill.getTotalAmount()) >= 0) {
            bill.setPaymentStatus(PaymentStatus.PAID);
        } else {
            bill.setPaymentStatus(PaymentStatus.PARTIALLY_PAID);
        }

        Bill updatedBill = billRepository.save(bill);
        return mapToDto(updatedBill);
    }

    @Override
    public byte[] generateInvoicePdf(Long billId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter writer = new PdfWriter(out);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            // Add Header
            Paragraph header = new Paragraph("HOTEL BOOKING INVOICE")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(20)
                    .setBold();
            document.add(header);

            document.add(new Paragraph("\n"));

            // Customer Info
            document.add(new Paragraph("Customer: " + bill.getCustomer().getName()));
            document.add(new Paragraph("Email: " + bill.getCustomer().getEmail()));
            document.add(new Paragraph("Invoice Date: " + bill.getDateOfIssue().toString()));
            document.add(new Paragraph("Payment Status: " + bill.getPaymentStatus().name()));
            
            document.add(new Paragraph("\n"));

            // Booking Details
            Booking booking = bill.getBooking();
            document.add(new Paragraph("Booking ID: " + booking.getId()));
            document.add(new Paragraph("Room Number: " + booking.getRoom().getRoomNumber()));
            document.add(new Paragraph("Check-in: " + booking.getCheckInDate().toString()));
            document.add(new Paragraph("Check-out: " + booking.getCheckOutDate().toString()));

            document.add(new Paragraph("\n"));

            // Summary Table
            Table table = new Table(UnitValue.createPercentArray(new float[]{3, 1})).useAllAvailableWidth();
            table.addHeaderCell(new Paragraph("Description").setBold());
            table.addHeaderCell(new Paragraph("Amount").setBold());

            table.addCell("Room Charges");
            table.addCell("$" + bill.getRoomCharges().toString());

            // Add extra services if any
            for(ServiceCharge charge : bill.getItemizedCharges()) {
                table.addCell("Service: " + charge.getDescription());
                table.addCell("$" + charge.getUnitPrice().toString());
            }

            table.addCell("Taxes (10%)");
            table.addCell("$" + bill.getTaxes().toString());

            table.addCell(new Paragraph("Total Amount").setBold());
            table.addCell(new Paragraph("$" + bill.getTotalAmount().toString()).setBold());

            document.add(table);
            document.close();

        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF invoice", e);
        }

        return out.toByteArray();
    }

    @Override
    public Page<BillDto> getAllBills(String search, PaymentStatus status, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        // Treat empty or blank search as null for the query
        String searchParam = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        
        // "Result come first and rest come after that" -> Use findAllWithPriority
        if (searchParam != null || status != null) {
            Page<Bill> bills = billRepository.findAllWithPriority(searchParam, status, pageable);
            return bills.map(this::mapToDto);
        } else {
            return billRepository.findAll(pageable).map(this::mapToDto);
        }
    }

    @Override
    public BillDto updateBillStatus(Long billId, PaymentStatus status) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));
        
        bill.setPaymentStatus(status);
        Bill updatedBill = billRepository.save(bill);
        return mapToDto(updatedBill);
    }

    @Override
    public Page<BillDto> getCustomerBills(String username, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Bill> bills = billRepository.findByCustomerUsername(username, pageable);
        return bills.map(this::mapToDto);
    }

    private BillDto mapToDto(Bill bill) {
        BillDto dto = new BillDto();
        dto.setId(bill.getId());
        dto.setCustomerId(bill.getCustomer().getId());
        dto.setCustomerName(bill.getCustomer().getName());
        dto.setCustomerUsername(bill.getCustomer().getUsername());
        dto.setBookingId(bill.getBooking().getId());
        dto.setRoomCharges(bill.getRoomCharges());
        dto.setServiceCharges(bill.getServiceCharges());
        dto.setTaxAmount(bill.getTaxes());
        dto.setDiscount(bill.getDiscounts());
        dto.setTotalAmount(bill.getTotalAmount());
        dto.setPaymentStatus(bill.getPaymentStatus());
        dto.setIssueDate(bill.getDateOfIssue().toLocalDate());

        List<ServiceChargeDto> chargeDtos = bill.getItemizedCharges().stream()
                .map(sc -> new ServiceChargeDto(sc.getId(), sc.getDescription(), sc.getUnitPrice()))
                .collect(Collectors.toList());
        dto.setItemizedCharges(chargeDtos);

        return dto;
    }
}
