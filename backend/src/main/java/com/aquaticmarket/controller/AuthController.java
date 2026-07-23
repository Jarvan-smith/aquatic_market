package com.aquaticmarket.controller;

import com.aquaticmarket.service.WeChatAuthService;
import com.aquaticmarket.service.WeChatService;
import com.aquaticmarket.service.RedisService;
import com.aquaticmarket.service.UserService;
import com.aquaticmarket.service.RoleService;
import com.aquaticmarket.repository.RoleRepository;
import com.aquaticmarket.service.MediaAuthService;
import com.aquaticmarket.service.MediaService;
import com.aquaticmarket.entity.User;
import com.aquaticmarket.entity.MediaFile;
import com.aquaticmarket.entity.RUCorrelation;
import com.aquaticmarket.entity.Role;
import com.aquaticmarket.model.WeChatSession;
import com.aquaticmarket.repository.RUCorrelationRepository;
import com.aquaticmarket.repository.MediaFileRepository;
import com.aquaticmarket.util.*;
import com.aquaticmarket.config.DEVConfig;

// import cn.hutool.log.Log;

import com.aquaticmarket.dto.LoginResponse;
import com.aquaticmarket.dto.WeChatPhoneResponse;
import com.aquaticmarket.dto.RoleDTO;
import com.aquaticmarket.dto.UserDTO;
import com.aquaticmarket.converter.BuildResponse;

import jakarta.validation.constraints.NotNull;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.Map;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.util.Base64;
import java.util.HashMap;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final RoleRepository roleRepository;
    @Value("${mediaServer.url}")
    private String mediaServerUrl;
    private final WeChatAuthService weChatAuthService;
    private final UserService userService;
    private final RoleService roleService;
    private final RedisService redisService;
    private final MediaAuthService mediaAuthService;
    private final MediaService mediaService;
    private final RUCorrelationRepository rUCorrelationRepository;
    private final MediaFileRepository mediaFileRepository;
    private final BuildResponse buildResponse;
    private final GenerateRolesInUserActivation generateRolesInUserActivation;

    /**           
     * 微信登录接口
     * @param code 微信登录code
     * @return 登录响应
     */
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/wxLogin")
    public ResponseEntity<Map<String, Object>> wxLogin(@RequestParam @NotNull String code,
    @RequestParam @NotNull String targetRole) {
    
        log.debug("use login interface, code: {}", code); // DEBUG级别
        
        if (!StringUtils.hasText(code)) {
            log.error("login failed: code is empty"); // ERROR级别
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("code invalid");
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        //  换取openid和session_key
        log.debug("start to get wechat session info with code:"+code);
        WeChatSession session = weChatAuthService.getSessionWithRetry(code);
        log.debug("get wechat session info success, session={}", session);
        if (session == null || !StringUtils.hasText(session.getOpenId())) {
            log.error("get wechat session failed: session={}", session); // ERROR级别
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("get session failed");
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        log.debug("targetRole:"+targetRole);
        log.debug("targetRole.length:"+targetRole.length());
        //  用户存在性检查
        log.debug("get session success,start to check user existence: openid={}", session.getOpenId());
        User user = userService.findByOpenId(session.getOpenId());
        log.debug("create User entity success, user={}|UserEnd", user);

        if (user == null) {
            //  新用户引导认证
            return guideRegistration(session);
        }

        // 解密RoleId
        long targetRoleId;
        try { 
            targetRoleId = AESUtil.decRoleId(targetRole);
         } catch(Exception e) {
            log.debug("wxLogin error:"+e);
            targetRoleId = user.getLastLoginRole();
         }
        log.debug("targetRoleId:"+targetRoleId);
        if (!roleService.isExistRole(targetRoleId)) {
            log.debug("role is not exist");
            // 引导新用户注册
            return guideRegistration(session);
        }
        RoleDTO roleDTO = roleService.DTOfindById(targetRoleId);
        if (roleDTO == null) {
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("user not found");
            newlResponse.setCode(404);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        log.debug("found role nickname={}", roleDTO.getNickName());
        //  生成双令牌
        String roleType = roleDTO.getRoleType();
        log.info("生成令牌: 用户ID={}, 角色ID={}, 角色类型={}", user.getId(), targetRoleId, roleType);
        JwtTokenUtil.TokenPair tokenPair = JwtTokenUtil.generateTokenPair(targetRoleId, roleType);
        String newAccessToken = tokenPair.getAccessToken();
        String newRefreshToken = tokenPair.getRefreshToken();
        log.debug("已生成AccessToken: {}", newAccessToken);
        // 存储refresh_token到redis
        redisService.storeRefreshToken(targetRoleId, newRefreshToken, 30L);
        log.debug("已存储RefreshToken到Redis: 角色ID={}", targetRoleId);
        // 产生roleKey
        String roleKey = AESUtil.encRoleId(Long.toString(targetRoleId));
        // 更新用户角色关系
        RUCorrelation rUCorrelation = rUCorrelationRepository.findByRoleId(targetRoleId);
        // 登录次数+1
        rUCorrelation.setLoginCount(rUCorrelation.getLoginCount()+1);
        // 更新lastloginrole
        user.setLastLoginRole(targetRoleId);
        userService.updateByUser(user);
        // 获取puToken
        String puToken = mediaAuthService.getMediaAuthInfo().get("puToken");
        // 应答
        LoginResponse loginResponse = LoginResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(newRefreshToken)
            .nickName(roleDTO.getNickName())
            .role(roleKey)
            .roleType(roleType)
            .avatarUrl(roleDTO.getAvatarUrl() != null ? roleDTO.getAvatarUrl().replace("\\", "/") : null)
            .phoneNum(roleDTO.getPhoneNum())
            .puToken(puToken)
            .user(generateRolesInUserActivation.UserActivationRoles(user.getId())) // 添加角色列表
            .status(roleDTO.getRoleStatus())
            .code(200)
            .build();
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(buildResponse.buildLoginResponse(loginResponse));
    }

    // 刷新令牌接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/refresh-token")
    public ResponseEntity<Map<String, Object>> refreshToken(@RequestBody Map<String, Object> requestBody) {
        String refreshToken = (String)requestBody.get("token");
        // 从token中提取roleId
        long roleId = Long.parseLong(JwtTokenUtil.extractRoleId(refreshToken));
        log.debug("use refreshToken interFace,roleId:{},refreshToken:{}",roleId,refreshToken);
        // 检查refreshtoken非空
        if (!StringUtils.hasText(refreshToken)) {
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("refreshToken invalid");
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }

        try {
            RoleDTO role = roleService.DTOfindById(roleId);
            String roleType = role.getRoleType();

            // 检查令牌类型
            if (!JwtTokenUtil.isType(refreshToken, "refresh")) {
                LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("refreshToken invalid");
                newlResponse.setCode(400);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
            }
            
            // 检查令牌是否过期
            if (JwtTokenUtil.isTokenExpired(refreshToken)) {
                LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("refreshToken expired");
                newlResponse.setCode(401);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
            }
            
            // 验证refresh_token
            boolean isValid = redisService.validateRefreshToken(refreshToken);
            if (!isValid) {
                LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("relogin please");
                newlResponse.setCode(401);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
            }

            // 生成新的双令牌(1h,30d)，使用新的TokenPair机制
            JwtTokenUtil.TokenPair tokenPair = JwtTokenUtil.generateTokenPair(roleId, roleType);
            String newAccessToken = tokenPair.getAccessToken();
            String newRefreshToken = tokenPair.getRefreshToken();
            // 存储新的refresh_token到redis，覆盖旧的
            redisService.storeRefreshToken(roleId, newRefreshToken, 30L);
            log.debug("已更新RefreshToken到Redis: 角色ID={}", roleId);
            // 更新lastloginrole
            RUCorrelation rUCorrelation = rUCorrelationRepository.findByRoleId(roleId);
            User user = userService.findById(rUCorrelation.getUserId());
            user.setLastLoginRole(roleId);
            userService.updateByUser(user);
            // 构建响应对象
            LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .code(200)
                .build();
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildResponse.buildLoginResponse(loginResponse));
        } 
        catch (Exception e) {
            log.debug("e:"+e);
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("Something unexpected happened");
            newlResponse.setCode(500);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));   
        }
    }

    // 用户信息提交接口 
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/wxRegister")
    public ResponseEntity<Map<String, Object>> wxRegister( 
        @RequestBody Map<String, Object> requestBody
        ) 
        {
        String nickName = (String) requestBody.get("nickName");
        String sessionKey = (String) requestBody.get("sessionKey");
        String phoneCode = (String) requestBody.get("phoneCode");
        log.debug("use Regist interface, sessionKey: {}", sessionKey); // DEBUG级别
        // 初始化mediares，imagesInfo变量，确保在try-catch块外可访问
        Map<String, Object> mediares = new HashMap<>();
        Map<String, Map<String, String>> imagesInfo = new HashMap<>();
        try {
            // 解析images JSON字符串
            Map<String, Object> imagesMap = (Map<String, Object>)requestBody.get("images");
            for (Map.Entry<String, Object> entry : imagesMap.entrySet()) {
                Object imageDataObj = entry.getValue();
                
                if (imageDataObj instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, String> imageData = (Map<String, String>) imageDataObj;
                    // 构建imagesInfo字典
                    Map<String, String> infoMap = new HashMap<>();
                    infoMap.put("purpose", imageData.get("purpose"));
                    infoMap.put("isPublic", imageData.get("isPublic"));
                    imagesInfo.put(entry.getKey(), infoMap);
                }
            }
            // 上传到媒体服务器，由于此时尚未有user，用0代替
            mediares = mediaService.uploadImages(0,imagesMap);
        } catch (Exception e) {
            log.debug("e:"+e);
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("Something unexpected happened");
                newlResponse.setCode(500);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(buildResponse.buildLoginResponse(newlResponse));
        }
        
        if (!StringUtils.hasText(sessionKey)) {
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("sessionKey invalid");
                newlResponse.setCode(400);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
                
        }
        // 获取openid和privateKey
        String decryptedSessionKey = AESUtil.decrypt(sessionKey);
        String openId = redisService.getOpenIdBySessionKey(decryptedSessionKey);
        String storedPrivateKey = redisService.getPrivateKeyByOpenid(openId);
        // 检查用户是否存在
        if (userService.findByOpenId(openId)!= null) {
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("sessionKey invalid");
                newlResponse.setCode(400);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
                
        }
        // 检查角色名非空
        if (nickName == null || nickName.isEmpty() ) {
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("nickName invalid");
                newlResponse.setCode(400);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        // 检查privatekey非空
        if (storedPrivateKey == null || storedPrivateKey.isEmpty()) {
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("session expired");
                newlResponse.setCode(400);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }


        // 解码privateKey
        PrivateKey privateKey = RSAKeyUtil.decodePrivateKey(storedPrivateKey);
        // 解码用户信息
        byte[] decodedNickName = Base64.getDecoder().decode(nickName);
        byte[] decodedPhoneCode = Base64.getDecoder().decode(phoneCode);
        // RSA解密用户数据
        String decryptedNickName = new String(RSAKeyUtil.decrypt(decodedNickName, privateKey), java.nio.charset.StandardCharsets.UTF_8);
        String decryptedPhoneCode = new String(RSAKeyUtil.decrypt(decodedPhoneCode, privateKey), java.nio.charset.StandardCharsets.UTF_8);
        log.debug("decryptedPhoneCode:"+decryptedPhoneCode);

        // 验证手机号
        WeChatPhoneResponse phoneResponse = WeChatService.getPhoneNumber(decryptedPhoneCode);
        if (phoneResponse.getErrcode() != 0) {
            log.debug("phoneResponse.getErrcode():"+phoneResponse.getErrcode());
            log.debug("phoneResponse.getErrmsg():"+phoneResponse.getErrmsg());
            log.debug("phoneResponse.getPhone_info():"+phoneResponse.getPhone_info());
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage(phoneResponse.getErrmsg());
            newlResponse.setCode(400);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
        String phoneNum = phoneResponse.getPhone_info().getPurePhoneNumber();
        log.debug("phoneNum:"+phoneNum);
        String countryCode = phoneResponse.getPhone_info().getCountryCode();

        try {
            // 创建role
            RoleDTO roleDTO = new RoleDTO();
            roleDTO.setNickName(decryptedNickName);
            roleDTO.setPhoneNum(phoneNum);
            roleDTO.setCountryCode("+"+countryCode);
            roleDTO.setRoleType("顾客");
            roleDTO.setRoleStatus("正常");
            log.debug("roleDTO.phoneNum:"+roleDTO.getPhoneNum());
            long roleId = roleService.createByRoleDTO(roleDTO).getId();
            // 插入数据库midiafiles
            Map <String, Object>resImages =(Map <String, Object>) mediares.get("data");
            Map <String, Object>avatar =(Map <String, Object>) resImages.get("1");
            Map <String, String>imageinfo =(Map <String, String>) imagesInfo.get("1");
            MediaFile newMediaFile = new MediaFile();
            newMediaFile.setFullUrl(avatar.get("fileUrl").toString());
            newMediaFile.setFileSize(((Integer) avatar.get("fileSize")).longValue());
            newMediaFile.setFileType(avatar.get("fileType").toString());
            newMediaFile.setThumbnailUrl(avatar.get("thumbnailUrl").toString());
            newMediaFile.setPurpose(imageinfo.get("purpose"));
            boolean isPublic = Boolean.parseBoolean(imageinfo.get("isPublic"));
            newMediaFile.setIsPublic(isPublic);
            newMediaFile.setRoleId(roleId);
            // 保存mediafile
            mediaFileRepository.save(newMediaFile);
            // 创建user
            UserDTO newUser = new UserDTO();
            newUser.setLastLoginRole(roleId); 
            newUser.setOpenId(openId);
            newUser.setPhoneNum(roleDTO.getPhoneNum());
            newUser.setTotalMediaSize(newMediaFile.getFileSize());
            newUser.setMaxMediaSize(DEVConfig.getUserMaxMediaSize());
            // 保存user
            User savedUser = userService.createByUserDTO(newUser);
            log.debug("newUser.getMaxMediaSize:"+newUser.getMaxMediaSize());
            if (savedUser == null) {
                log.error("create user failed");
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("code", 500);
                errorResponse.put("message", "create user failed");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(errorResponse);
            }
            // 创建user和role关联
            RUCorrelation association = new RUCorrelation();
            association.setUserId(savedUser.getId());
            association.setRoleId(roleId);
            association.setAssociationStatus(1);
            association.setLoginCount(1);
            rUCorrelationRepository.save(association);
           
            
            // 更新角色
            roleDTO.setAvatarUrl(newMediaFile.getFullUrl());
            roleService.updateByRoleDTOAndId(roleId,roleDTO);
            RoleDTO newdRoleDTO = roleService.DTOfindById(roleId);
            // 生成令牌
            String roleType = newdRoleDTO.getRoleType();
            JwtTokenUtil.TokenPair tokenPair = JwtTokenUtil.generateTokenPair(roleId, roleType);
            String accessToken = tokenPair.getAccessToken();
            String refreshToken = tokenPair.getRefreshToken();
            // 存储refreshToken
            redisService.storeRefreshToken(roleId, refreshToken, 30L);
            // 生成前端管理角色的key
            String roleKey = AESUtil.encRoleId(Long.toString(roleId));
            // 获取puToken
            String puToken = mediaAuthService.getMediaAuthInfo().get("puToken");
            
            // 构建登录响应对象
            LoginResponse loginResponse = LoginResponse.builder()
                .role(roleKey)
                .roleType(roleType)
                .nickName(roleDTO.getNickName())
                .avatarUrl(newMediaFile.getFullUrl())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .puToken(puToken)
                .phoneNum(newdRoleDTO.getPhoneNum())
                .status(roleDTO.getRoleStatus())
                .code(200)
                .build();
            
            // 构建标准化响应格式，确保正确序列化
            ResponseEntity res =  ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildResponse.buildLoginResponse(loginResponse));
            return res;
        } catch (Exception e) {
            log.debug("Exception:"+e);
            log.error("Exception:"+e);
            LoginResponse newlResponse = new LoginResponse();
            newlResponse.setErrorMessage("Something unexpected happened");
            newlResponse.setCode(500);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse.buildLoginResponse(newlResponse));
        }
    }
    
    // 商家入驻接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/businessRegister")
    public ResponseEntity<Map<String, Object>> businessRegister(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        log.debug("use updateRole interface");
        
        String nickName = (String) requestBody.get("nickName");
        // 重名返回400
        if (roleService.isExistNickName(nickName)){
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "名称已存在");
            return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
        }
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        long userId = rUCorrelationRepository.findByRoleId(roleId).getUserId();
        User user = userService.findById(userId);
        String phoneCode = (String) requestBody.get("phoneCode");
        String countryCode;
        String phoneNum;
        Map<String, Object> mediares = new HashMap<>();
        // 解析images JSON字符串
        Map<String, Object> imagesMap = (Map<String, Object>)requestBody.get("images");
        // 检查images长度
        if (imagesMap.size() > 9) {
            log.debug("imagesMap.size():"+imagesMap.size());
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "number of images must less than 10");
            return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
        }
        // 处理手机号
        if (phoneCode.equals("")) {
            phoneNum = roleService.findById(roleId).getPhoneNum();
            countryCode = roleService.findById(roleId).getCountryCode();
        } else {
            WeChatPhoneResponse phoneResponse = WeChatService.getPhoneNumber(phoneCode);
            if (phoneResponse.getErrcode() != 0) {
                log.debug("phoneResponse.getErrcode():"+phoneResponse.getErrcode());
                log.debug("phoneResponse.getErrmsg():"+phoneResponse.getErrmsg());
                log.debug("phoneResponse.getPhone_info():"+phoneResponse.getPhone_info());
                LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage(phoneResponse.getErrmsg());
                newlResponse.setCode(400);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(buildResponse.buildLoginResponse(newlResponse));
            }
            phoneNum = phoneResponse.getPhone_info().getPurePhoneNumber();
            log.debug("phoneNum:"+phoneNum);
            countryCode = "+"+phoneResponse.getPhone_info().getCountryCode();
        }
        
        // 上传到媒体服务器
        mediares = mediaService.uploadImages(user.getId(), imagesMap);
        Map <String, Object>resImages =(Map <String, Object>) mediares.get("data");
        // 创建dto
        RoleDTO roleDTO = new RoleDTO();
        roleDTO.setNickName(nickName);
        roleDTO.setRoleType("商家");
        roleDTO.setRoleStatus("审核中");
        roleDTO.setPhoneNum(phoneNum);
        roleDTO.setCountryCode(countryCode);
        // 根据dto创建role
        Role newRole = roleService.createByRoleDTO(roleDTO);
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
            mediaFile.setIsPublic(Boolean.parseBoolean(image.get("isPublic")));
            mediaFile.setRoleId(newRole.getId());

            MediaFile savedMediaFile = mediaFileRepository.save(mediaFile);
            if (savedMediaFile.getPurpose().equals("AVATAR")) {
                newRole.setAvatarUrl(savedMediaFile.getFullUrl());
            }
            else if (savedMediaFile.getPurpose().equals("IDFRONT")) {
                newRole.setIdFrontUrl(savedMediaFile.getFullUrl());
            }
            else if (savedMediaFile.getPurpose().equals("IDBACK")) {        
                newRole.setIdBackUrl(savedMediaFile.getFullUrl());
            }
            else if (savedMediaFile.getPurpose().equals("BUSINESSLICENSE")) {
                newRole.setBusinessLicenseUrl(savedMediaFile.getFullUrl());
            }
            else if (savedMediaFile.getPurpose().equals("ROLEQUALIFICATION")) {
                
            }
            else {
                log.error("businessRegister:purpose invalid ,savedMediaFile.getPurpose():"+savedMediaFile.getPurpose());
                // 抛出异常，应该触发事务回滚
                throw new RuntimeException("图片用途无效");
            }
        }
        // 更新role表
        roleService.updateByRole(newRole);
        RoleDTO Dto = roleService.DTOfindById(newRole.getId());
        // 插入用户角色关系
        RUCorrelation rUCorrelation = new RUCorrelation();
        rUCorrelation.setRoleId(newRole.getId());
        rUCorrelation.setUserId(userId);
        rUCorrelation.setAssociationStatus(1);
        rUCorrelation.setLoginCount(1);
        rUCorrelationRepository.save(rUCorrelation);
        // 更新user表的lastLoginRole
        user.setLastLoginRole(newRole.getId());
        // 产生jwt令牌
        log.info("生成令牌: 用户ID={}, 角色ID={}, 角色类型={}", user.getId(), newRole.getId(), "商家");
        JwtTokenUtil.TokenPair tokenPair = JwtTokenUtil.generateTokenPair(newRole.getId(), "商家");
        String newAccessToken = tokenPair.getAccessToken();
        String newRefreshToken = tokenPair.getRefreshToken();
        log.debug("已生成AccessToken: {}", newAccessToken);
        // 存储refresh_token到redis
        redisService.storeRefreshToken(newRole.getId(), newRefreshToken, 30L);
        // 产生roleKey
        String roleKey = AESUtil.encRoleId(Long.toString(newRole.getId()));
        // 应答
        LoginResponse loginResponse = LoginResponse.builder()
        .accessToken(newAccessToken)
        .refreshToken(newRefreshToken)
        .nickName(Dto.getNickName())
        .role(roleKey)
        .roleType("商家")
        .avatarUrl(Dto.getAvatarUrl() != null ? Dto.getAvatarUrl().replace("\\", "/") : null)
        .phoneNum(Dto.getPhoneNum())
        .user(generateRolesInUserActivation.UserActivationRoles(user.getId())) // 添加角色列表
        .status(Dto.getRoleStatus())
        .code(200)
        .build();
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(buildResponse.buildLoginResponse(loginResponse));

        
        
    }

    // 角色信息更新接口 
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/updateRole")
    public ResponseEntity<Map<String, Object>> updateRole(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        log.debug("use updateRole interface");
        String nickName = (String) requestBody.get("nickName");
        Boolean avatarChanged = (Boolean) requestBody.get("avatarChanged");
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        long userId = rUCorrelationRepository.findByRoleId(roleId).getUserId();
        if(!avatarChanged) {
            log.debug("no avatarChanged");
            Role role = roleService.findById(roleId);
            role.setNickName(nickName);
            roleRepository.save(role);
            // // 应答
            LoginResponse loginResponse = LoginResponse.builder()
                .nickName(nickName)
                .avatarUrl(role.getAvatarUrl())
                .build();
            return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(buildResponse.buildLoginResponse(loginResponse));
        }
        // 初始化mediares，imagesInfo变量，确保在try-catch块外可访问
        Map<String, Object> mediares = new HashMap<>();
        Map<String, Map<String, String>> imagesInfo = new HashMap<>();
        
        try {
            // 解析images JSON字符串
            Map<String, Object> imagesMap = (Map<String, Object>)requestBody.get("images");
            log.debug("imagesMap:"+imagesMap);
            for (Map.Entry<String, Object> entry : imagesMap.entrySet()) {
                Object imageDataObj = entry.getValue();
                
                if (imageDataObj instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, String> imageData = (Map<String, String>) imageDataObj;
                    // 构建imagesInfo字典
                    Map<String, String> infoMap = new HashMap<>();
                    infoMap.put("purpose", imageData.get("purpose"));
                    infoMap.put("isPublic", imageData.get("isPublic"));
                    imagesInfo.put(entry.getKey(), infoMap);
                }
            }
            // 上传到媒体服务器
            mediares = mediaService.uploadImages(userId, imagesMap);
        } catch (Exception e) {
            log.debug("e:"+e);
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage(e.getMessage());
                newlResponse.setCode(500);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(buildResponse.buildLoginResponse(newlResponse));
        }
        
        try {
            Map <String, Object>resImages =(Map <String, Object>) mediares.get("data");
            Map <String, Object>avatar =(Map <String, Object>) resImages.get("1");
            Map <String, String>imageinfo =(Map <String, String>) imagesInfo.get("1");
            // 插入数据库midiafiles
            MediaFile newMediaFile = new MediaFile();
            newMediaFile.setFullUrl(avatar.get("fileUrl").toString());
            newMediaFile.setFileSize(((Integer) avatar.get("fileSize")).longValue());
            newMediaFile.setFileType(avatar.get("fileType").toString());
            newMediaFile.setThumbnailUrl(avatar.get("thumbnailUrl").toString());
            newMediaFile.setPurpose(imageinfo.get("purpose"));
            boolean isPublic = Boolean.parseBoolean(imageinfo.get("isPublic"));
            newMediaFile.setIsPublic(isPublic);
            newMediaFile.setRoleId(roleId);
            mediaFileRepository.save(newMediaFile);
            
            // 更新role信息
            RoleDTO Dto = roleService.DTOfindById(roleId);
            Dto.setNickName(nickName);
            Dto.setAvatarUrl(newMediaFile.getFullUrl());
            log.debug("Dto.avatarUrl:"+Dto.getAvatarUrl());
            roleService.updateByRoleDTOAndId(roleId, Dto);
            // // 应答
            LoginResponse loginResponse = LoginResponse.builder()
                .nickName(nickName)
                .avatarUrl(Dto.getAvatarUrl())
                .build();
            return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(buildResponse.buildLoginResponse(loginResponse));
            
        } catch (Exception e) {
            log.debug("e:"+e);
            LoginResponse newlResponse = new LoginResponse();
                newlResponse.setErrorMessage("Something unexpected happened");
                newlResponse.setCode(500);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(buildResponse.buildLoginResponse(newlResponse));
        }
    }
    
    // 角色状态更新接口 
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/getRoleStatus")
    public ResponseEntity<Map<String, Object>> getRoleStatus(
        HttpServletRequest request) {
        log.debug("use getRoleStatus interFace");
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        RoleDTO DTO = roleService.DTOfindById(roleId);
        Map<String, Object> response = new HashMap<>();
            response.put("status", DTO.getRoleStatus());
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    // 引导注册
    private ResponseEntity<Map<String, Object>> guideRegistration(WeChatSession session) {
        log.debug("start guideRegistration");
        // 存储键sessionkey，值openid,过期时间3600秒
        redisService.storeOpenIdBySessionKey(session.getSessionKey(), session.getOpenId(), 3600L);
        log.debug("already save sessionKey to Redis");
        
        // 加密sessionkey
        String encryptedSessionKey = AESUtil.encrypt(session.getSessionKey());
        log.debug("encryptedSessionKey={}", encryptedSessionKey);
        // 生成密钥对
        KeyPair keyPair = RSAKeyUtil.generateKeyPair();
        // 转换为string
        String privateKey = RSAKeyUtil.encodePrivateKey(keyPair);
        String publicKey = RSAKeyUtil.encodePublicKey(keyPair);
        log.debug("privateKey:"+privateKey);
        log.debug("publicKey:"+publicKey);
        // 存储键openid，值privateKey,过期时间3600秒
        redisService.storePrivateKeyByOpenId( session.getOpenId(), privateKey, 3600);
        log.debug("storePrivateKeyByOpenId_success");
        
        // 构建响应数据
        LoginResponse loginResponse = LoginResponse.builder()
            .sessionKey(encryptedSessionKey)
            .publicKey(publicKey)
            .errorMessage("need register")
            .code(401) //401前端跳转注册页面
            .build();
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(buildResponse.buildLoginResponse(loginResponse));
        }

}
