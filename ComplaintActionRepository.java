package com.hotel.booking.repository;

import com.hotel.booking.entity.ComplaintAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplaintActionRepository extends JpaRepository<ComplaintAction, Long> {

    List<ComplaintAction> findByComplaintIdOrderByActionDateDesc(Long complaintId);
}
