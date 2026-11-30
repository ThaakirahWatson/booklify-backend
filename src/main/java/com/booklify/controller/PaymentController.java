package com.booklify.controller;

import com.booklify.domain.Order;
import com.booklify.domain.Payment;
import com.booklify.domain.enums.PaymentStatus;
import com.booklify.service.IPaymentService;
import com.booklify.service.OrderService;
import com.booklify.util.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
//Lungela Nkunkuma 222491582

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @Autowired
    private IPaymentService paymentService;

    private final OrderService orderService;

    @Autowired
    public PaymentController(IPaymentService paymentService, OrderService orderService) {
        this.paymentService = paymentService;
        this.orderService = orderService;
    }

    @PostMapping("/create")
    public ResponseEntity<Payment> createPayment(@RequestBody Payment payment) {
        if (payment == null) {
            return ResponseEntity.badRequest().build();
        }
        // The user in the body must be the caller (admins may pay for anyone)
        if (!AuthUtil.canAccess(payment.getUser())) {
            return ResponseEntity.status(403).build();
        }
        // ...and the order being paid must exist and belong to the caller
        Order order = findOrder(payment.getOrder() == null ? null : payment.getOrder().getOrderId());
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        if (!AuthUtil.canAccess(order.getRegularUser())) {
            return ResponseEntity.status(403).build();
        }
        Payment savedPayment = paymentService.save(payment);
        return ResponseEntity.status(201).body(savedPayment);
    }

    @PutMapping("/update/{paymentId}")
    public ResponseEntity<Payment> updatePayment(@PathVariable Long paymentId, @RequestBody Payment payment) {
        if (payment == null || paymentId == null) {
            return ResponseEntity.badRequest().build();
        }

         Payment updatedPayment = new Payment.Builder()
                .copy(payment)
                .setPaymentId(paymentId)
                .build();

        updatedPayment = paymentService.update(updatedPayment);
        if (updatedPayment == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updatedPayment);
    }

    @DeleteMapping("/delete/{paymentId}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long paymentId) {
        if (paymentId == null) {
            return ResponseEntity.badRequest().build();
        }

        boolean isDeleted = paymentService.deleteById(paymentId);
        if (!isDeleted) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/getById/{paymentId}")
    public ResponseEntity<Payment> getPaymentById(@PathVariable Long paymentId) {
        if (paymentId == null) {
            return ResponseEntity.badRequest().build();
        }

        Payment payment;
        try {
            payment = paymentService.findById(paymentId);
        } catch (RuntimeException e) {
            payment = null; // the service throws when not found
        }
        if (payment == null) {
            return ResponseEntity.notFound().build();
        }
        if (!AuthUtil.canAccess(payment.getUser())) {
            return ResponseEntity.status(403).build();
        }

        return ResponseEntity.ok(payment);
    }

    @GetMapping("/getAll")
    public ResponseEntity<List<Payment>> getAllPayments() {
        List<Payment> payments = paymentService.getAll();
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/getByUser/{userId}")
    public ResponseEntity<List<Payment>> getPaymentsByUser(@PathVariable Long userId) {
        if (userId == null) {
            return ResponseEntity.badRequest().build();
        }
        if (!AuthUtil.canAccess(userId)) {
            return ResponseEntity.status(403).build();
        }

        List<Payment> payments = paymentService.findByUser(userId);
        if (payments == null || payments.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(payments);
    }

    @GetMapping("/getByStatus/{status}")
    public ResponseEntity<List<Payment>> getPaymentsByStatus(@PathVariable PaymentStatus status) {
        if (status == null) {
            return ResponseEntity.badRequest().build();
        }

        List<Payment> payments = paymentService.findByStatus(status);
        if (payments == null || payments.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(payments);
    }

    @PostMapping("/{paymentId}/refund")
    public ResponseEntity<Void> refundPayment(@PathVariable Long paymentId, @RequestParam double amount) {
        if (paymentId == null || amount <= 0) {
            return ResponseEntity.badRequest().build();
        }

        try {
            paymentService.processRefund(paymentId, amount);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok().build();
    }

    // null when not found (the service throws instead)
    private Order findOrder(Long orderId) {
        try {
            return orderId == null ? null : orderService.findById(orderId);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
