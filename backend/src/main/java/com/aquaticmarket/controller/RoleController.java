package com.aquaticmarket.controller;

import com.aquaticmarket.service.RoleService;
import com.aquaticmarket.service.MediaService;
import com.aquaticmarket.service.UserService;
import com.aquaticmarket.entity.Role;
import com.aquaticmarket.entity.MediaFile;
import com.aquaticmarket.entity.User;
import com.aquaticmarket.entity.Address;
import com.aquaticmarket.converter.AddressConverter;
import com.aquaticmarket.entity.RoleQualification;
import com.aquaticmarket.util.AESUtil;
import com.aquaticmarket.converter.RoleConverter;
import com.aquaticmarket.repository.RoleRepository;
import com.aquaticmarket.repository.AddressRepository;
import com.aquaticmarket.repository.MediaFileRepository;
import com.aquaticmarket.repository.RoleQualificationRepository;
import com.aquaticmarket.repository.RUCorrelationRepository;
import com.aquaticmarket.dto.RoleDTO;
import com.aquaticmarket.dto.RoleSimpleDTO;
import com.aquaticmarket.dto.RoleQualificationDTO;
import com.aquaticmarket.dto.AddressDTO;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;

import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/role")
public class RoleController {
    private final RoleService roleService;
    private final RoleRepository roleRepository;
    private final RUCorrelationRepository rUCorrelationRepository;
    private final RoleQualificationRepository roleQualificationRepository;
    private final MediaFileRepository mediaFileRepository;
    private final RoleConverter roleConverter;
    private final MediaService mediaService;
    private final UserService userService;
    private final AddressConverter addressConverter;
    private final AddressRepository addressRepository;

    // 检查用户名接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/checkName")
    public ResponseEntity<Map<String, Object>>checkName(@RequestBody Map<String, Object> requestBody) {
        String nickName = (String) requestBody.get("nickName");
        
        // Check if nickName is null
        if (nickName == null) {
            
            return badRequest("nickName cannot be null");
        }
        
        boolean isExistNickName = roleService.isExistNickName(nickName);
        Map<String, Object> response = new HashMap<>();
        response.put("isExists", isExistNickName);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 访问商家列表
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/enterpriseAccess")
    public ResponseEntity<Map<String, Object>>enterpriseAccess(HttpServletRequest request) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        // 验证是否是运维人员
        if (!verifyOprater(roleId)) {
            return badRequest("NO Permission");
        }
        Map<String, Object> response = new HashMap<>();
        List<RoleSimpleDTO> status1Results = roleRepository.findByRoleStatusAndRoleType(1, "商家");
        response.put("审核中", status1Results);
        List<RoleSimpleDTO> status2Results = roleRepository.findByRoleStatusAndRoleType(2, "商家");
        response.put("未正常营业", status2Results);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);

    }

    // 商家全部信息更新
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/updateDetails")
    public ResponseEntity<Map<String, Object>>updateDetails(HttpServletRequest request, 
    @RequestBody Map<String, Object> requestBody) {
        log.debug("use updateDetails");
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
       
        // 验证是否是运维人员
        if (!verifyOprater(roleId)) {
            Role user = roleService.findById(roleId);
            if(user.getRoleStatus() == 1){
                return badRequest("NO Permission");
            }else {
                return updateDetailsByOperations(roleId, requestBody, roleId);
            }
        }
        long merchantId = AESUtil.decRoleId((String) requestBody.get("id"));
        return updateDetailsByOperations(merchantId, requestBody, roleId);
        
    }

    private ResponseEntity<Map<String, Object>> updateDetailsByOperations(
        long merchantId, @RequestBody Map<String, Object> requestBody, long roleId) {
        // 检查属性完备
        if(
            requestBody.get("roleStatus") == null ||
            requestBody.get("businessAddress") == null ||
            requestBody.get("businessScope") == null ||
            requestBody.get("businessTerm") == null ||
            requestBody.get("businessType") == null ||
            requestBody.get("countryCode") == null ||
            requestBody.get("operator") == null ||
            requestBody.get("registrationDate") == null ||
            requestBody.get("socialCreditCode") == null ){
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "dataIncomplete");
            return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
        }
        String roleStatus = (String)requestBody.get("roleStatus");
        String businessAddress = (String)requestBody.get("businessAddress");
        String businessScope = (String)requestBody.get("businessScope");
        String businessTerm = (String)requestBody.get("businessTerm");
        String businessType = (String)requestBody.get("businessType");
        String countryCode = (String)requestBody.get("countryCode");
        String operator = (String)requestBody.get("operator");
        String registrationDate = (String)requestBody.get("registrationDate");
        String socialCreditCode = (String)requestBody.get("socialCreditCode");
        List<Map<String, String>> qualifications = (List<Map<String, String>>)requestBody.get("qualifications");
        Map<String, Object> imagesMap = (Map<String, Object>)requestBody.get("images");
        log.debug("imagesMap:"+imagesMap);
        
        // role更新信息
        
        log.debug("merchantId:"+merchantId);
        List<RoleQualification> oldqualifications = roleQualificationRepository.findByRoleId(merchantId);
        Role roleToUpdate = roleService.findById(merchantId);
        RoleDTO merchant = roleConverter.RoleToDTO(roleToUpdate);
        log.debug("roleStatus:"+roleStatus);
        if (roleStatus.equals("营业中") && merchantId != roleId ) {
            merchant.setRoleStatus(roleStatus);
        }else if(merchantId == roleId){
            merchant.setRoleStatus("审核中");
        }else {
            merchant.setRoleStatus("未正常营业");
        }
        log.debug("merchant.getRoleStatus():"+merchant.getRoleStatus());
        merchant.setBusinessAddress(businessAddress);
        merchant.setBusinessScope(businessScope);
        merchant.setBusinessTerm(businessTerm);
        merchant.setBusinessType(businessType);
        merchant.setCountryCode(countryCode);
        merchant.setOperator(operator);
        merchant.setRegistrationDate(registrationDate);
        merchant.setSocialCreditCode(socialCreditCode);
        log.debug("Long.toString(roleId):"+Long.toString(roleId));
        log.debug("oldqualifications.size():"+oldqualifications.size());
        // 已更新图片的资质文件键列表
        List <String> changedKeyList = new ArrayList<>();
        List <Long> updatedIdList = new ArrayList<>();
        // 图片未更新的资质文件直接更新到数据库
        // 首次更新
        if(oldqualifications.size() < 1){
            log.debug("the first times:");
            qualifications.forEach(item->{
                // 没有更改图片的则：
                if(item.get("id") != null) {
                   RoleQualification newRoleQualification = new RoleQualification();
                   newRoleQualification.setExpirationTime(item.get("expirationTime"));
                   newRoleQualification.setRoleId(merchantId);
                   newRoleQualification.setQualificationUrl(item.get("qualificationUrl"));
                   newRoleQualification.setTitle(item.get("title"));
                   roleQualificationRepository.save(newRoleQualification);
                }else {
                    // 已更新图片的添加imageMap中的key(item.get("qualificationUrl")与imageMap中的key相同)
                    changedKeyList.add(item.get("qualificationUrl"));
                }
            });
        }
        // 非首次更新
        else {
            log.debug("not the first times");
            qualifications.forEach(item->{
                // 没有更改图片的则：
                if(item.get("id") != null) {
                    log.debug("id:"+item.get("id"));
                    RoleQualification newRoleQualification = roleService.findQualificationById(Long.valueOf(item.get("id")));
                    newRoleQualification.setExpirationTime(item.get("expirationTime"));
                    newRoleQualification.setRoleId(merchantId);
                    newRoleQualification.setTitle(item.get("title"));
                    updatedIdList.add(Long.valueOf(item.get("id")));
                    roleQualificationRepository.save(newRoleQualification);
                }else {
                     // 已更新图片的添加imageMap中的key(item.get("qualificationUrl")与imageMap中的key相同)
                    changedKeyList.add(item.get("qualificationUrl"));
                }
            });
            log.debug("updatedIdList.size():"+updatedIdList.size());
            if(updatedIdList.size() == 0){
                // 非首次更新且所有图片都更新，则移除所有qualification
                roleQualificationRepository.dedeleteByRoleId(merchantId);
            }else {
                // 移除不在已更新列表内的qualification
                roleQualificationRepository.deleteByRoLeIdAndNotInIdList(merchantId, updatedIdList);
            }
        }
        log.debug("changedKeyList:"+changedKeyList);

        // 处理图片
        for(String key : imagesMap.keySet()) {
            log.debug("imagesMap.key:"+key);
        }
        log.debug("imagesMap.size():"+imagesMap.size());
        Map<String, Object> mediares = new HashMap<>();
        // 检查images长度
        if (imagesMap.size() > 8) {
            log.debug("imagesMap.size():"+imagesMap.size());
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "number of images must less than 9");
            return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
        }
        if (imagesMap.size() > 0){
            User user = userService.findById(rUCorrelationRepository.findByRoleId(merchantId).getUserId());
            // 上传到媒体服务器
            log.debug("Start to upload mediaServer");
            mediares = mediaService.uploadImages(user.getId(), imagesMap);
            // 解包媒体服务器返回数据
            Map <String, Object>resImages =(Map <String, Object>) mediares.get("data");
            // 遍历imagesMap
            for (Map.Entry<String, Object> entry : imagesMap.entrySet()) {
                String key = entry.getKey();
                Map <String, String>image =(Map <String, String>)entry.getValue();
                Map <String, Object>resimage =(Map <String, Object>)resImages.get(key);
                MediaFile mediaFile = new MediaFile();
                mediaFile.setFileSize(((Integer)resimage.get("fileSize")).longValue());
                mediaFile.setFileType(resimage.get("fileType").toString());
                mediaFile.setFullUrl(resimage.get("fileUrl").toString());
                mediaFile.setThumbnailUrl(resimage.get("thumbnailUrl").toString());
                mediaFile.setPurpose(image.get("purpose"));
                log.debug("image.purpose:"+image.get("purpose"));
                mediaFile.setIsPublic(Boolean.parseBoolean(image.get("isPublic")));
                mediaFile.setRoleId(merchantId);

                MediaFile savedMediaFile = mediaFileRepository.save(mediaFile);
                log.debug("savedMediaFile.getPurpose():"+savedMediaFile.getPurpose());
                log.debug("is equals:"+savedMediaFile.getPurpose().equals("IDBACK"));
                if (savedMediaFile.getPurpose().equals("AVATAR")) {
                    merchant.setAvatarUrl(savedMediaFile.getFullUrl());
                }
                else if (savedMediaFile.getPurpose().equals("IDFRONT")) {
                    log.debug("IDFRONT changed");
                    merchant.setIdFrontUrl(savedMediaFile.getFullUrl());
                }
                else if (savedMediaFile.getPurpose().equals("IDBACK")) {
                    log.debug("IDBACK changed");
                    merchant.setIdBackUrl(savedMediaFile.getFullUrl());
                }
                else if (savedMediaFile.getPurpose().equals("BUSINESSLICENSE")) {
                    log.debug("BUSINESSLICENSE changed");
                    merchant.setBusinessLicenseUrl(savedMediaFile.getFullUrl());
                }
                else if (savedMediaFile.getPurpose().equals("ROLEQUALIFICATION")) {
                    if(qualifications.size() < 1){
                        throw new RuntimeException("qualifications is empty but ROLEQUALIFICATION uploaded");
                    }
                    changedKeyList.forEach(item->{
                        log.debug("item:"+item+" key:"+key);
                        log.debug("is equals:"+item.equals(key));
                        if(item.equals(key)) {
                            qualifications.forEach(file->{
                                log.debug("item:"+item+" filequalificationUrl:"+file.get("qualificationUrl"));
                                log.debug("is equals:"+file.get("qualificationUrl").equals(item));

                                if(file.get("qualificationUrl").equals(item)) {
                                log.debug("new RoleQualification");
                                RoleQualification newRoleQualification = new RoleQualification();
                                newRoleQualification.setRoleId(merchantId);
                                newRoleQualification.setQualificationUrl(savedMediaFile.getFullUrl());
                                newRoleQualification.setExpirationTime(file.get("expirationTime"));
                                newRoleQualification.setTitle(file.get("title"));
                                roleQualificationRepository.save(newRoleQualification);
                                log.debug("save RoleQualification over");
                                }
                            });
                        }
                    });
                }
                else {
                    log.error("businessRegister:purpose invalid ,savedMediaFile.getPurpose():"+savedMediaFile.getPurpose());
                    // 抛出异常，应该触发事务回滚
                    throw new RuntimeException("图片用途无效");
                }
            }
        }
        try {
            boolean success = roleService.updateEnterpriseByoperations(merchantId, merchant, Long.toString(roleId));
            log.debug("success:"+success);
            if (success) {
            Map<String, Object> response = new HashMap<>();
            response.put("status", "merchant updated");
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
            }
        } catch (Exception e){
            log.debug("updateDetails faile:"+e.getMessage());
            Map<String, Object> response = new HashMap<>();
            response.put("status", "failed");
            return ResponseEntity.internalServerError()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
        }
        Map<String, Object> response = new HashMap<>();
            response.put("status", "failed");
            return ResponseEntity.internalServerError()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // 商家全部信息访问
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/merchantDetails")
    public ResponseEntity<Map<String, Object>>merchantDetails(HttpServletRequest request, 
        @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        Map<String, Object> response = new HashMap<>();
        Object idObj = requestBody.get("id");
        // 验证是否是运维人员
        if (!verifyOprater(roleId)) {
            // 请求者为本人
            Role merchant = roleService.findById(roleId);
            // 请求者状态为”审核中“则返回400
            if (merchant.getRoleStatus() == 1) {
               return badRequest("NO Permission");
            }
            // 其他状态返回请求者全部信息（去掉roleid）
            List<RoleQualificationDTO> qualifications = roleQualificationRepository.findDtoByRoleId(roleId);
            RoleDTO merchantDto = roleConverter.RoleToDTO(merchant);
            response.put("merchantDetails", merchantDto);
            response.put("qualifications", qualifications);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
        }
        log.debug("ADM request");
        long merchantId = AESUtil.decRoleId((String) idObj);
        log.debug("merchantId:"+merchantId);
        // 审核对象实例
        Role merchant = roleService.findById(merchantId);
        // 构建响应
        List<Map<String, String>> simpleQualifications = new ArrayList<>();
        List<RoleQualification> qualifications = roleQualificationRepository.findByRoleId(merchantId);
        List<MediaFile> qualificationMedias = mediaFileRepository.findByRoleIdAndPurpose(merchantId, "ROLEQUALIFICATION");
        if(qualifications.size() == 0){qualificationMedias.forEach(item -> {
            Map <String, String> qualificationUrls =new HashMap<>();
            qualificationUrls.put("id",Long.toString(item.getId()));
            qualificationUrls.put("qualificationUrl",item.getFullUrl());
            simpleQualifications.add(qualificationUrls);
        });}else {qualifications.forEach(item ->{
            Map <String, String> qualificationUrls =new HashMap<>();
            qualificationUrls.put("id",Long.toString(item.getId()));
            qualificationUrls.put("qualificationUrl",item.getQualificationUrl());
            qualificationUrls.put("title",item.getTitle());
            qualificationUrls.put("expirationTime",item.getExpirationTime()); 
            simpleQualifications.add(qualificationUrls);
            });
        };
        response.put("merchantDetails", merchant);
        response.put("qualifications", simpleQualifications);
        log.debug("response:"+response);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }
    
    // 歇业接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/merchantColsed")
    public ResponseEntity<Map<String, Object>>merchantColsed(HttpServletRequest request){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        Role role = roleService.findById(roleId);
        role.setRoleStatus(2);
        roleRepository.save(role);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "未正常营业");
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 新增地址接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/createAddress")
    public ResponseEntity<Map<String, Object>>createAddress(HttpServletRequest request,@RequestBody Map<String, Object> requestBody){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use createAddress interface,roleId:"+roleId);
        Boolean isReceivingAddress = (Boolean) requestBody.get("isReceivingAddress");
        String district = (String) requestBody.get("district");
        String addressDetail = (String) requestBody.get("addressDetail");
        String fullName = (String) requestBody.get("fullName");
        String phoneNum = (String) requestBody.get("phoneNum");
        List<Address> addresses = addressRepository.findAllByRoleId(roleId);
        // 限制每个角色最多地址数10
        if(addresses.size() >9) {
            return badRequest("Number of addresses out of limit:10");
        }
        Address newaAddress = new Address();
        newaAddress.setIsReceivingAddress(isReceivingAddress);
        newaAddress.setRoleId(roleId);
        newaAddress.setDistrict(district);
        newaAddress.setAddressDetail(addressDetail);
        newaAddress.setFullName(fullName);
        newaAddress.setPhoneNum(phoneNum);
        // 首个收货地址，发货地址设为默认
        if(isReceivingAddress && addressRepository.findReceivingAddressesByRoleId(roleId).size() == 0){
            newaAddress.setIsDefault(true);
        }
        else if(!isReceivingAddress && addressRepository.findShippingAddressesByRoleId(roleId).size() == 0) {
            newaAddress.setIsDefault(true);
        }
        else {newaAddress.setIsDefault(false);}
        addressRepository.save(newaAddress);
        Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // 删除地址接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/deleteAddress")
    public ResponseEntity<Map<String, Object>>deleteAddress(HttpServletRequest request,@RequestBody Map<String, Object> requestBody){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use deleteAddress interface,roleId:"+roleId);
        long addressId = (Integer)requestBody.get("id");
        Address address = addressRepository.findById(addressId).orElse(null);
        if(address == null) {
            return badRequest("target address is null");
        }
        // 验证是否是本人删除
        if(address.getRoleId() != roleId) {
            return badRequest("NO Permission");
        }
        addressRepository.delete(address);
         Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // 修改地址接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/changAddress")
    public ResponseEntity<Map<String, Object>>changAddress(HttpServletRequest request,@RequestBody Map<String, Object> requestBody){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use changAddress interface,roleId:"+roleId);
        long addressId = (Integer)requestBody.get("id");
        Boolean isReceivingAddress = (Boolean) requestBody.get("isReceivingAddress");
        String district = (String) requestBody.get("district");
        String addressDetail = (String) requestBody.get("addressDetail");
        String fullName = (String) requestBody.get("fullName");
        String phoneNum = (String) requestBody.get("phoneNum");
        Address address = addressRepository.findById(addressId).orElse(null);
        if(address == null) {
            return badRequest("target address is null");
        }
        // 验证是否是本人修改
        if(address.getRoleId() != roleId) {
            return badRequest("NO Permission");
        }
        address.setIsReceivingAddress(isReceivingAddress);
        address.setDistrict(district);
        address.setAddressDetail(addressDetail);
        address.setFullName(fullName);
        address.setPhoneNum(phoneNum);
        addressRepository.save(address);
        Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // 访问地址列表接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/accessAddressList")
    public ResponseEntity<Map<String, Object>>accessAddressList(HttpServletRequest request,@RequestBody Map<String, Object> requestBody){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use accessAddressList interface,roleId:"+roleId);
        List<Address> addresses = addressRepository.findAllByRoleId(roleId);
        // 转换为dto（去掉roleid）
        List<AddressDTO> addressDTOs = addresses.stream()
            .map(addressConverter::AddressToDTO)
            .collect(java.util.stream.Collectors.toList());
        Map<String, Object> response = new HashMap<>();
            response.put("data", addressDTOs);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }
    
    // 设置默认地址
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/setDefault")
    public ResponseEntity<Map<String, Object>>setDefault(HttpServletRequest request,@RequestBody Map<String, Object> requestBody){
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use setDefault interface,roleId:"+roleId);
        long addressId = (Integer)requestBody.get("id");
        Address targetAddress = addressRepository.findById(addressId).orElse(null);
        if(targetAddress == null) {
            return badRequest("targetAddress is null");
        }
        Boolean isReceivingAddress = targetAddress.getIsReceivingAddress();
        if(isReceivingAddress) {
            List<Address> addresses = addressRepository.findReceivingAddressesByRoleId(roleId);
            addresses.forEach(item -> {
                item.setIsDefault(false);
            });
        }
        else{
            List<Address> addresses = addressRepository.findShippingAddressesByRoleId(roleId);
            addresses.forEach(item -> {
                item.setIsDefault(false);
            });
        }
        targetAddress.setIsDefault(true);
        addressRepository.save(targetAddress);
        Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // 定义非法请求返回函数
    private ResponseEntity<Map<String, Object>> badRequest(String message ){
        Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", message);
            return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
    }

    // 验证是否是运维人员
    private boolean verifyOprater (long roleId) {
        Role operater = roleService.findById(roleId);
        log.debug("operater.getRoleType:"+operater.getRoleType());
        return operater.getRoleType().equals("运维");
    }
}
