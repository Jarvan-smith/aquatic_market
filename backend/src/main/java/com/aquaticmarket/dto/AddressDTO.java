package com.aquaticmarket.dto;

import lombok.Data;

@Data
public class AddressDTO {
    private Long id;
    private Boolean isReceivingAddress;
    private Boolean isDefault;
    private String district;
    private String addressDetail;
    private String fullName;
    private String phoneNum;
}
