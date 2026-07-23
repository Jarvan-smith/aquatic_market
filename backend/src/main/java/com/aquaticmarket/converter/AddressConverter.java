package com.aquaticmarket.converter;

import com.aquaticmarket.dto.AddressDTO;
import com.aquaticmarket.entity.Address;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AddressConverter {
    public AddressDTO AddressToDTO(Address Address) {
        AddressDTO AddressDTO = new AddressDTO();
        if (Address.getId() != null) {
            AddressDTO.setId(Address.getId());
        }
        if (Address.getIsReceivingAddress() != null){
            AddressDTO.setIsReceivingAddress(Address.getIsReceivingAddress());
        }
        if (Address.getIsDefault() != null){
            AddressDTO.setIsDefault(Address.getIsDefault());
        }
        if (Address.getDistrict() != null){
            AddressDTO.setDistrict(Address.getDistrict());
        }
        if (Address.getAddressDetail() != null){
            AddressDTO.setAddressDetail(Address.getAddressDetail());
        }
        if (Address.getFullName() != null){
            AddressDTO.setFullName(Address.getFullName());
        }
        if (Address.getPhoneNum() != null){
            AddressDTO.setPhoneNum(Address.getPhoneNum());
        }
        return AddressDTO;
    }
}
