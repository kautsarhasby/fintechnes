package com.fintechnes.payment_engine.messaging;

import java.util.Map;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.fintechnes.payment_engine.config.QueueConfig;

import lombok.extern.slf4j.Slf4j;

@Component 
@Slf4j 
public class PaymentReceiptConsumer {


    @RabbitListener(queues = QueueConfig.PAYMENT_QUEUE)
    public void handlePaymentSuccessEvent(Map<String,Object> eventPayload){
        log.info("[Worker]c Receiveing redemption event : {}",eventPayload);

        String username = eventPayload.get("username").toString();
        String contractNumber = eventPayload.get("contractNumber").toString();
        String installmentNumber = eventPayload.get("installmentNumber").toString();
        String amountPaid = eventPayload.get("amountPaid").toString();

        log.info("[DIGITAL RECEIPT] Official Receipt Rp{} for contract {} (Installment number-{}) successfully sent to customer '{}'",
                amountPaid, contractNumber, installmentNumber, username);
    }

}
