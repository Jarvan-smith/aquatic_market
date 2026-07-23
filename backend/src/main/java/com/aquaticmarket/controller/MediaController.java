package com.aquaticmarket.controller;

import com.aquaticmarket.dto.MediaResponse;
import com.aquaticmarket.converter.BuildResponse;
import com.aquaticmarket.service.MediaAuthService;
import com.aquaticmarket.util.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.extern.slf4j.Slf4j;
import java.lang.Exception;
import jakarta.servlet.http.HttpServletRequest;


@Slf4j
@RestController
@RequestMapping("/api/media")
public class MediaController {
    @Autowired
    private MediaAuthService mediaAuthService;

    @Autowired
    private BuildResponse buildResponse;

    @PostMapping("/permit")
    public ResponseEntity<?> accessPermit(
        HttpServletRequest request
    ){
        // 从请求属性中获取roleId，这是在JwtAuthenticationFilter中设置的
        String roleId = (String) request.getAttribute("roleId");
        log.debug("从请求属性获取roleId:" + roleId);
        try {
        String prToken = mediaAuthService.getPrToken();
        MediaResponse mediaResponse = new MediaResponse();
        mediaResponse.setPrToken(prToken);
        mediaResponse.setCode(200);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(buildResponse.buildMediaResponse(mediaResponse));
        } catch (Exception e) {
            log.debug("e:"+e);
            MediaResponse mediaResponse = new MediaResponse();
            mediaResponse.setCode(500);
            mediaResponse.setErrorMessage("Something unexpected happened");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildResponse.buildMediaResponse(mediaResponse));
        }
    }
}