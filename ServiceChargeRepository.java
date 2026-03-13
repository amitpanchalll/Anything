package com.hotel.booking.repository;

import com.hotel.booking.entity.ServiceCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceChargeRepository extends JpaRepository<ServiceCharge, Long> {
    
    List<ServiceCharge> findByBillId(Long billId);
}
