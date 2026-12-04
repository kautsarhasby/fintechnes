package com.fintechnes.payment_engine.entity;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.*;

@Entity 
@Table(name = "contracts")
@Getter @Setter 
@NoArgsConstructor @AllArgsConstructor 
@Builder
public class Contract {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String contractNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal principalAmount;
    
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal remainingBalance;
    
    @Column(nullable = false)
    private Integer tenor;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContractStatus status;
}
