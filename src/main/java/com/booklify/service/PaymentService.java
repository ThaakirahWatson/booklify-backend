package com.booklify.service;

import com.booklify.domain.Payment;
import com.booklify.domain.enums.PaymentStatus;
import com.booklify.repository.PaymentRepository;
import com.booklify.repository.RegularUserRepository;
import com.booklify.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
//Lungela Nkunkuma 222491582

@Service
public class PaymentService implements IPaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RegularUserRepository regularUserRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Override
    public Payment save(Payment payment) {
        validateUserAndOrder(payment);
        return paymentRepository.save(payment);
    }

    @Override
    public Payment findById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));
    }

    @Override
    public Payment update(Payment payment) {
        validateUserAndOrder(payment);
        Payment existing = findById(payment.getPaymentId());

        Payment updatedPayment = new Payment.Builder()
                .copy(existing)
                .setUser(regularUserRepository.findById(payment.getUser().getId())
                        .orElseThrow(() -> new RuntimeException("User not found with id: " + payment.getUser().getId())))
                .setOrder(orderRepository.findById(payment.getOrder().getOrderId())
                        .orElseThrow(() -> new RuntimeException("Order not found with id: " + payment.getOrder().getOrderId())))
                .setPaymentMethod(payment.getPaymentMethod())
                .setAmountPaid(payment.getAmountPaid())
                .setPaymentStatus(payment.getPaymentStatus())
                .build();

        return paymentRepository.save(updatedPayment);
    }

    @Override
    public boolean deleteById(Long id) {
        Payment payment = findById(id);
        paymentRepository.delete(payment);
        return true;
    }

    @Override
    public List<Payment> getAll() {
        return paymentRepository.findAll();
    }

    @Override
    public List<Payment> findByUser(Long userId) {
        return paymentRepository.findByUser_Id(userId);
    }

    @Override
    public List<Payment> findByStatus(PaymentStatus status) {
        return paymentRepository.findByPaymentStatus(status);
    }

    @Override
    public boolean processRefund(Long paymentId, double amount) {
        Payment payment = findById(paymentId);
        java.math.BigDecimal amountBigDecimal = java.math.BigDecimal.valueOf(amount);

        if (payment.getPaymentStatus() != PaymentStatus.COMPLETED) {
            throw new RuntimeException("Only completed payments can be refunded");
        }
        if (amountBigDecimal.compareTo(java.math.BigDecimal.ZERO) <= 0 || amountBigDecimal.compareTo(payment.getAmountPaid()) > 0) {
            throw new RuntimeException("Refund amount must be positive and ≤ original payment");
        }

        Payment refundedPayment = new Payment.Builder()
                .copy(payment)
                .setPaymentStatus(PaymentStatus.REFUNDED)
                .build();

        paymentRepository.save(refundedPayment);
        return true;
    }

    // A missing user/order or a null id gets the same "not found" error
    // (the repositories throw IllegalArgumentException for a null id)
    private void validateUserAndOrder(Payment payment) {
        Long userId = payment.getUser() == null ? null : payment.getUser().getId();
        if (userId == null || !regularUserRepository.existsById(userId)) {
            throw new RuntimeException("User not found with id: " + userId);
        }
        Long orderId = payment.getOrder() == null ? null : payment.getOrder().getOrderId();
        if (orderId == null || !orderRepository.existsById(orderId)) {
            throw new RuntimeException("Order not found with id: " + orderId);
        }
    }
}
