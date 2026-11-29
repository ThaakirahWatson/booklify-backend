package com.booklify.repository;

import com.booklify.domain.Payment;
import com.booklify.domain.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByUser_Id(Long userId);
    List<Payment> findByPaymentStatus(PaymentStatus paymentStatus);
}
