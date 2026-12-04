package com.fintechnes.payment_engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.fintechnes.payment_engine.entity.Contract;
import com.fintechnes.payment_engine.entity.PaymentStatus;
import com.fintechnes.payment_engine.repository.ContractRepository;
import com.fintechnes.payment_engine.repository.PaymentTransactionRepository;
import com.fintechnes.payment_engine.service.PaymentService;

@SpringBootTest 
class PaymentConcurrencyTest {
    
    @Autowired
    private PaymentService paymentService;

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private PaymentTransactionRepository paymentRepository;

    @Test
    void testConcurrentPaymentWithSameIdempotencyKey() throws InterruptedException {
        String contractNumber = "MBF-2026-0001";
        int installmentNumber = 10; 
        String username = "budi";
        String sharedIdempotencyKey = "JUNIT-RACE-" + UUID.randomUUID();

        Contract beforeContract = contractRepository.findByContractNumber(contractNumber).orElseThrow();
        BigDecimal initialBalance = beforeContract.getRemainingBalance();

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        List<Object> statuses = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    readyLatch.countDown(); 
                    startLatch.await();     

                    Map<String, Object> response = paymentService.processPayment(
                            sharedIdempotencyKey,
                            contractNumber,
                            installmentNumber,
                            username
                    );
                    statuses.add(response.get("status"));
                } catch (Exception e) {
                    statuses.add("ERROR: " + e.getMessage());
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        doneLatch.await();
        executor.shutdown();

        long successCount = statuses.stream()
                .filter(s -> PaymentStatus.SUCCESS.equals(s))
                .count();
        long duplicateCount = statuses.stream()
                .filter(s -> PaymentStatus.ALREADY_PROCESSED.equals(s))
                .count();

        Contract afterContract = contractRepository.findByContractNumber(contractNumber).orElseThrow();
        BigDecimal expectedBalance = initialBalance.subtract(
                afterContract.getPrincipalAmount().divide(BigDecimal.valueOf(afterContract.getTenor()))
        );

        System.out.println("Result 10 Thread: " + statuses);
        System.out.println("Beginning Balance: " + initialBalance + " | Ending Balance: " + afterContract.getRemainingBalance());

        assertEquals(1, successCount, "Only 1 successfully transaction");
        assertEquals(9, duplicateCount, "9 other transactions statuses must be ALREADY_PROCESSED");
        assertEquals(0, expectedBalance.compareTo(afterContract.getRemainingBalance()), "Balance deducted only once");
    }
}
