package com.fintechnes.payment_engine.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.fintechnes.payment_engine.config.QueueConfig;
import com.fintechnes.payment_engine.entity.Contract;
import com.fintechnes.payment_engine.entity.ContractStatus;
import com.fintechnes.payment_engine.entity.Installment;
import com.fintechnes.payment_engine.entity.InstallmentStatus;
import com.fintechnes.payment_engine.entity.PaymentStatus;
import com.fintechnes.payment_engine.entity.PaymentTransaction;
import com.fintechnes.payment_engine.repository.ContractRepository;
import com.fintechnes.payment_engine.repository.InstallmentRepository;
import com.fintechnes.payment_engine.repository.PaymentTransactionRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentTransactionRepository paymentRepository;
    private final InstallmentRepository installmentRepository;
    private final ContractRepository contractRepository;
    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    @CacheEvict(value = "contract_details", key = "#contractNumber")
    public Map<String, Object> processPayment(
            String idempotencyKey,
            String contractNumber,
            int installmentNumber,
            String loggedInUsername) {
        String redisKey = "payment:idem:" + idempotencyKey;
        Boolean isNew = redisTemplate.opsForValue()
                .setIfAbsent(redisKey, "LOCKED", Duration.ofHours(24));

        if (Boolean.FALSE.equals(isNew)) {
            log.warn("DUPLICATE KEY DETECTED! idempotencyKey: {}", idempotencyKey);
            return Map.of(
                    "idempotencyKey", idempotencyKey,
                    "status", PaymentStatus.ALREADY_PROCESSED,
                    "message", "This transaction has been processed and locked");
        }

        try {
            if (paymentRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
                return Map.of(
                        "idempotencyKey", idempotencyKey,
                        "status", PaymentStatus.ALREADY_PROCESSED);
            }

            Installment installment = installmentRepository
                    .findByContractContractNumberAndInstallmentNumber(contractNumber, installmentNumber)
                    .orElseThrow(() -> new RuntimeException("Installment number: " + installmentNumber + " not found"));

            if (!installment.getContract().getUser().getUsername().equals(loggedInUsername)) {
                throw new AccessDeniedException("Access denied: this contract not belong to you");
            }

            if (installment.getStatus() == InstallmentStatus.PAID) {
                throw new RuntimeException("Installment number: " + installmentNumber + " has been paid before.");
            }

            Contract contract = contractRepository.findByIdWithLock(installment.getContract().getId())
                    .orElseThrow(() -> new RuntimeException("Contract not found"));

            BigDecimal payAmount = installment.getNominal();
            BigDecimal newBalance = contract.getRemainingBalance().subtract(payAmount);
            if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
                newBalance = BigDecimal.ZERO;
                contract.setStatus(ContractStatus.PAID_OFF);
            }
            contract.setRemainingBalance(newBalance);
            contractRepository.save(contract);

            installment.setStatus(InstallmentStatus.PAID);
            installmentRepository.save(installment);

            PaymentTransaction trx = PaymentTransaction.builder()
                    .idempotencyKey(idempotencyKey)
                    .contractNumber(contractNumber)
                    .installmentNumber(installmentNumber)
                    .amount(payAmount)
                    .paidAt(LocalDateTime.now())
                    .status(PaymentStatus.SUCCESS)
                    .build();
            paymentRepository.save(trx);

            Map<String, Object> receiptEvent = Map.of(
                    "idempotencyKey", idempotencyKey,
                    "username", loggedInUsername,
                    "contractNumber", contractNumber,
                    "installmentNumber", installmentNumber,
                    "amountPaid", payAmount,
                    "remainingBalance", newBalance,
                    "contractStatus", contract.getStatus(),
                    "status", PaymentStatus.SUCCESS);

            rabbitTemplate.convertAndSend(
                    QueueConfig.PAYMENT_EXCHANGE,
                    QueueConfig.PAYMENT_ROUTING_KEY,
                    receiptEvent);

            return receiptEvent;
        } catch (Exception e) {
            redisTemplate.delete(redisKey);
            throw e;
        }
    }

}
