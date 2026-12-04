package com.fintechnes.payment_engine.entity;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.*;


@Entity 
@Table(name = "installments")
@Getter @Setter 
@NoArgsConstructor @AllArgsConstructor 
@Builder 
public class Installment {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Column(nullable = false)
    private Integer installmentNumber;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal nominal;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InstallmentStatus status;
}
