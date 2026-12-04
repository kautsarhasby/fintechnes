package com.fintechnes.payment_engine.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration 
public class QueueConfig {
    
    public static final String PAYMENT_QUEUE = "payment.receipt.queue";
    public static final String PAYMENT_EXCHANGE = "payment.exchange";
    public static final String PAYMENT_ROUTING_KEY = "payment.success";

    @Bean 
    public Queue paymentQueue(){
        return new Queue(PAYMENT_QUEUE,true);
    } 

    @Bean
    public DirectExchange paymentExchange(){
        return new DirectExchange(PAYMENT_EXCHANGE);
    }

    @Bean 
    public Binding paymentBinding(Queue paymentQueue, DirectExchange directExchange){
        return BindingBuilder.bind(paymentQueue).to(directExchange).with(PAYMENT_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter(){
        return new JacksonJsonMessageConverter();
    }
}