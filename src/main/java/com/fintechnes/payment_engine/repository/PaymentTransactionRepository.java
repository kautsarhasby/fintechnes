package com.fintechnes.payment_engine.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fintechnes.payment_engine.entity.PaymentTransaction;



public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long>{
    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);
}
