package com.aquaticmarket.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "addresses")
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_id", unique = true, nullable = false)
    private Long roleId;

    @Column(name = "is_receiving_address", nullable = false)
    private Boolean isReceivingAddress;

    @Column(name = "is_default", nullable = false)
    private Boolean isDefault;

    @Column(name = "district")
    private String district;

    @Column(name = "address_detail", nullable = false, length = 40)
    private String addressDetail;

    @Column(name = "full_name", length = 10)
    private String fullName;

    @Column(name = "phone_num", length = 20)
    private String phoneNum;
}