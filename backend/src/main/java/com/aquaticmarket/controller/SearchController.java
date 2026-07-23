package com.aquaticmarket.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.aquaticmarket.service.ProductService;
import com.aquaticmarket.service.RoleService;
import com.aquaticmarket.util.AESUtil;

import jakarta.servlet.http.HttpServletRequest;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/search")
public class SearchController {
    private final ProductService productService;
    private final RoleService roleService;

    // 首页数据接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/byType")
    public ResponseEntity<Map<String, Object>> homeLogged(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId") != null? (String)request.getAttribute("roleId") : "-1");
        log.debug("use /search/byType ,roleId"+roleId);
        String roleType = new String();
        if(roleId == -1) {
            roleType = "顾客";
        }else {
            roleType = roleService.findById(roleId).getRoleType();
        }
        int limit = (Integer)requestBody.get("limit");
        int offset = (Integer)requestBody.get("offset");
        String detailType = (String)requestBody.get("detailType");
        String productType = (String)requestBody.get("productType");
        String sortType = (String)requestBody.get("sortType");
        if(limit > 20 || limit < 0) {
            return badRequest("limit must between 0 and 20");
        }
        if (offset < 0) {
            return badRequest("offset must bigger than -1");
        }
        Map<String, Object> response = productService.searchProductData("", detailType, productType, sortType, Long.toString(roleId), roleType, limit, offset);
        System.out.println("response:"+response);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 未登录首页数据接口（已弃用）
    // @Transactional(rollbackFor = Exception.class)
    // @PostMapping("/home/unlogin")
    // public ResponseEntity<Map<String, Object>> homeUnlog(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
    //     int limit = (Integer)requestBody.get("limit");
    //     int offset = (Integer)requestBody.get("offset");
    //     if(limit > 20 || limit < 0) {
    //         return badRequest("limit must between 0 and 20");
    //     }
    //     if (offset != 0) {
    //         return badRequest("only one page accept");
    //     }
    //     Map<String, Object> response = productService.searchProductData("", "", "", "顾客", limit, 0);
    //     System.out.println("response:"+response);
    //     return ResponseEntity.ok()
    //         .contentType(MediaType.APPLICATION_JSON)
    //         .body(response);
    // }

    // 搜索接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/product")
    public ResponseEntity<Map<String, Object>> search(HttpServletRequest request, @RequestBody Map<String, Object> requestBody) {
        long roleId = Long.valueOf((String)request.getAttribute("roleId"));
        String encRoleId = AESUtil.encRoleId(Long.toString(roleId));
        log.debug("use /search/product roleId:"+roleId);
        String roleType = roleService.findById(roleId).getRoleType();
        int limit = (Integer)requestBody.get("limit");
        int offset = (Integer)requestBody.get("offset");
        String keyWords = (String)requestBody.get("keyWords");
        String sortType = (String)requestBody.get("sortType");
        log.debug("sortType:"+sortType);
        if(keyWords == null) {
            return badRequest("keyWords must not null");
        }
        if(limit > 20 || limit < 0) {
            return badRequest("limit must between 0 and 20");
        }
        if (offset < 0) {
            return badRequest("offset must bigger than -1");
        }
        Map<String, Object> response = productService.searchProductData(keyWords, "", "", sortType, encRoleId, roleType, limit, offset);
        System.out.println("response:"+response);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }
    // 提交参数错误响应
    private ResponseEntity<Map<String, Object>> badRequest(String message) {
        // 标记当前事务回滚，避免不合法状态被部分提交
        try {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception ignored) {}
         Map<String, Object> errorResponse =new HashMap<>();
         errorResponse.put("code", 400);
         errorResponse.put("error", message);
         return ResponseEntity.status(HttpStatus.BAD_REQUEST)
             .contentType(MediaType.APPLICATION_JSON)
             .body(errorResponse);
    }

}
