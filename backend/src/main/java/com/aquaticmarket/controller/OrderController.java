package com.aquaticmarket.controller;

import com.aquaticmarket.entity.Order;
import com.aquaticmarket.dto.OrderSimpleDTO;
import com.aquaticmarket.entity.Product;
import com.aquaticmarket.entity.User;
import com.aquaticmarket.entity.RUCorrelation;
import com.aquaticmarket.entity.MiddleLab;
import com.aquaticmarket.entity.Specification;
import com.aquaticmarket.service.OrderService;
import com.aquaticmarket.service.WeChatService;
import com.aquaticmarket.service.ProductDetailSnapshotService;
import com.aquaticmarket.entity.ProductDetailSnapshot;
import com.aquaticmarket.repository.AddressRepository;
import com.aquaticmarket.repository.MiddleLabRepository;
import com.aquaticmarket.repository.OrderRepository;
import com.aquaticmarket.repository.ProductRepository;
import com.aquaticmarket.repository.RUCorrelationRepository;
import com.aquaticmarket.repository.UserRepository;
import com.aquaticmarket.repository.SpecificationRepository;
import com.aquaticmarket.util.AESUtil;

import cn.hutool.log.Log;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.math.BigDecimal;
import java.util.Enumeration;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/order")
public class OrderController {
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final SpecificationRepository specificationRepository;
    private final RUCorrelationRepository rUCorrelationRepository;
    private final UserRepository userRepository;
    private final MiddleLabRepository middleLabRepository;
    private final OrderRepository orderRepository;
    private final ProductDetailSnapshotService productDetailSnapshotService;
    private final OrderService orderService;
    private final WeChatService weChatService;

    // 创建订单接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createProduct(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        long buyerId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use orderCreate interface buyerId:"+buyerId);
        long snapshotId = AESUtil.decSnapshotId((String)requestBody.get("snapshotId"));
        log.debug("snapshotId:"+snapshotId);
        ProductDetailSnapshot snapshot = productDetailSnapshotService.findById(snapshotId).orElse(null);
        if(snapshot == null){
            return badRequest("target snapshot is null");
        }
        Product product = productRepository.findById(snapshot.getProductId()).orElse(null);
        if(product == null){
            return badRequest("target product is null");
        }
        if(!product.getProductStatus().equals("热售中")){
            return badRequest("product status has changed");
        }
        ProductDetailSnapshot lastSnapshot = productDetailSnapshotService.getLatestSnapshotByProductId(product.getId()).orElse(null);
        if(lastSnapshot.getId() != snapshotId) {
            return badRequest("product is not the latest");
        }
        long receivingAddressId = (Integer)requestBody.get("receivingAddressId")!=null? (Integer)requestBody.get("receivingAddressId"):-1;
        if(receivingAddressId == -1) {
            return badRequest("请填写收货地址");
        }
        long selectedSpecificationId = (Integer)requestBody.get("selectedSpecificationId");
        String purchaseWay = (String)requestBody.get("purchaseWay");
        Short quantity = Short.valueOf(requestBody.get("quantity").toString());
        if (quantity <= 0) {
            return badRequest("购买数量必须大于0");
        }
        long sallerId = product.getRoleId();
        // 防空指针
        Long shippingAddressId = addressRepository.findDefaultShippingAddressByRoleId(sallerId)
            .map(address -> (long) address.getId())
            .orElse(null);
        if (shippingAddressId == null) {
            return badRequest("商家未设置默认发货地址");
        }
        // 处理规格，转换为字符串
        Specification selectedSpe = specificationRepository.findById(selectedSpecificationId).orElse(null);
        if(selectedSpe == null) {
            return badRequest("target Specification is null");
        }
        MiddleLab middleLab = middleLabRepository.findByProductId(product.getId());
        // 构建规格字符串
        StringBuilder selectedSpeStringBuilder = new StringBuilder();
        selectedSpeStringBuilder.append(middleLab.getSpePar1Name()).append(":").append(selectedSpe.getSpePar1());
        
        // 如果规格参数2名称不为空，则添加
        if(middleLab.getSpePar2Name() != null && !middleLab.getSpePar2Name().isEmpty()) {
            selectedSpeStringBuilder.append(",").append(middleLab.getSpePar2Name()).append(":").append(selectedSpe.getSpePar2());
        }
        // 如果规格参数3名称不为空，则添加
        if(middleLab.getSpePar3Name() != null && !middleLab.getSpePar3Name().isEmpty()) {
            selectedSpeStringBuilder.append(",").append(middleLab.getSpePar3Name()).append(":").append(selectedSpe.getSpePar3());
        }
        // 如果规格参数4名称不为空，则添加
        if(middleLab.getSpePar4Name() != null && !middleLab.getSpePar4Name().isEmpty()) {
            selectedSpeStringBuilder.append(",").append(middleLab.getSpePar4Name()).append(":").append(selectedSpe.getSpePar4());
        }
        // 如果规格参数5名称不为空，则添加
        if(middleLab.getSpePar5Name() != null && !middleLab.getSpePar5Name().isEmpty()) {
            selectedSpeStringBuilder.append(",").append(middleLab.getSpePar5Name()).append(":").append(selectedSpe.getSpePar5());
        }
        String selectedSpeString = selectedSpeStringBuilder.toString();
        log.debug("selectedSpeString:"+selectedSpeString);
        // 新建订单
        Order order = new Order();
        // 产生订单号
        order.setId(Long.valueOf(orderService.generateOrderId()));
        order.setProductSnapshotId(snapshotId);
        order.setReceivingAddressId(receivingAddressId);
        order.setShippingAddressId(shippingAddressId);
        order.setSelectedSpecification(selectedSpeString);
        order.setSellerId(sallerId);
        order.setBuyerId(buyerId);
        order.setPurchaseWay(purchaseWay);
        order.setQuantity(quantity);
        order.setOrderStatus("待付款");
        // 设置商品图片URL和商品名称
        order.setImageUrl(product.getImageUrl());
        order.setProductName(product.getProductName());
        // 根据购买方式和数量计算订单金额
        if(purchaseWay.equals("拼团")) {
            order.setAmountOrder(selectedSpe.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }else if (purchaseWay.equals("单独购买")) {
            order.setAmountOrder(selectedSpe.getPrice1().multiply(BigDecimal.valueOf(quantity)));
        }else{
            return badRequest("purchase way invalid");
        }
        // 由于活动还没做，目前实付金额与订单金额相同 TODO
        Order saved = orderRepository.save(order);
        // 应答
        Map<String, Object> response =new HashMap<>();
        response.put("code", 200);
        response.put("orderId", saved.getId());
        response.put("amountOrder", saved.getAmountOrder());
        response.put("orderId", saved.getId());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 订单列表接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/buyerOrderList")
    public ResponseEntity<Map<String, Object>> buyerOrderList(HttpServletRequest request) {
        long buyerId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use buyerOrderList interface buyerId:"+buyerId);
        List<OrderSimpleDTO> orderDTOList = orderService.findByBuyerIdWithSellerName(buyerId);
        // 应答
        Map<String, Object> response =new HashMap<>();
        response.put("code", 200);
        response.put("data", orderDTOList);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(response);
    }

    // 订单支付接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/prepay")
    public ResponseEntity<Map<String, Object>> prePay(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        long buyerId = Long.valueOf((String)request.getAttribute("roleId"));
        log.debug("use orderPrePay interface buyerId:"+buyerId);
        long orderId = (Long)requestBody.get("orderId");
        Order order = orderService.findById(orderId).orElse(null);
        if(order == null) {
            return badRequest("orderId invalid");
        }
        if(buyerId != order.getBuyerId()){
            return badRequest("buyer invalid");
        }
        User user = userRepository.findById(rUCorrelationRepository.findByRoleId(buyerId).getUserId()).orElse(null);
        if(user == null){
            return badRequest("user not found");
        }
        String openid = user.getOpenId();
        // 获得prepayId - 将金额从元转换为分
        BigDecimal amountInCents = order.getAmountOrder().multiply(BigDecimal.valueOf(100));
        String prepayId = weChatService.getPrepayId(openid, amountInCents, String.valueOf(orderId), order.getProductName());
        // 生成签名并应答
        Map<String, String> prepay;
        try {
            prepay = weChatService.generatePayRespone(prepayId);
        } catch (Exception e) {
            log.error("生成支付响应失败", e);
            return badRequest("生成支付响应失败");
        }
        Map<String, Object> respone = new HashMap<>();
        respone.put("code", 200);
        respone.put("data", prepay);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(respone);
    }

    // 支付回调接口
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/notify")
    public ResponseEntity<Map<String, Object>> notify(
        @RequestBody Map<String, Object> requestBody,
        HttpServletRequest request){
        log.debug("use orderNotify interface");
        log.debug("requestBody:"+requestBody);
        log.debug("request:"+request);
        
        // 验签
        try {
            // 将请求头转换为Map<String, String>
            Map<String, String> headers = new HashMap<>();
            Enumeration<String> headerNames = request.getHeaderNames();
            while (headerNames.hasMoreElements()) {
                String headerName = headerNames.nextElement();
                headers.put(headerName, request.getHeader(headerName));
            }
            
            // 将请求体转换为JSON字符串
            ObjectMapper objectMapper = new ObjectMapper();
            String body = objectMapper.writeValueAsString(requestBody);
            
            // 调用WeChatService的验签方法
            boolean isSignatureValid = weChatService.verifyCallbackSignature(headers, body);
            
            if (!isSignatureValid) {
                log.error("微信支付回调验签失败");
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("code", "FAIL");
                errorResponse.put("message", "验签失败");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorResponse);
            }
            
            log.info("微信支付回调验签成功");
            log.debug("requestBody after sign verify: {}", requestBody);
            String summary = (String)requestBody.get("summary");
            log.debug("summary value: {}, type: {}", summary, summary != null ? summary.getClass().getName() : "null");
            // 使用equals方法比较字符串内容，而不是==或!=运算符
            if(summary == null || !"支付成功".equals(summary)) {
                log.debug("summary check failed: {}", summary);
                return badRequest("summary is not success");
            }
            // 解密
            Map<String, String> resource = (Map<String, String>)requestBody.get("resource");
            log.debug("resource:"+resource);
            Map<String, Object> result = weChatService.decryptCallbackResource(resource.get("associated_data"), resource.get("nonce"), resource.get("ciphertext"));
            log.debug("result:"+result);
            // 修改订单
            // 安全地获取订单号，支持数值类型
            Object outTradeNoObj = result.get("out_trade_no");
            long orderId;
            if (outTradeNoObj instanceof String) {
                orderId = Long.valueOf((String)outTradeNoObj);
            } else if (outTradeNoObj instanceof Number) {
                orderId = ((Number)outTradeNoObj).longValue();
            } else {
                log.error("无效的订单号类型: {}", outTradeNoObj.getClass().getName());
                return badRequest("无效的订单号");
            }
            
            Map<String, Object> amount = (Map<String, Object>)result.get("amount");
            
            // 安全地获取金额，支持数值类型，并将分转换为元
            Object totalObj = amount.get("payer_total");
            BigDecimal total;
            if (totalObj instanceof String) {
                total = BigDecimal.valueOf(Long.parseLong((String)totalObj)).divide(BigDecimal.valueOf(100));
            } else if (totalObj instanceof Number) {
                total = BigDecimal.valueOf(((Number)totalObj).longValue()).divide(BigDecimal.valueOf(100));
            } else {
                log.error("无效的金额类型: {}", totalObj.getClass().getName());
                return badRequest("无效的金额");
            }
            Order order  = orderService.findById(orderId).orElse(null);
            if (order == null) {
                log.debug("order is null");
                return badRequest("order not found");
            }
            order.setAmountPaid(total);
            order.setOrderStatus("团购中");
            log.debug("order:"+order);
            orderRepository.save(order);
            // 增销量，减库存 TODO
            // 拼团相关代码 TODO
            Map<String, Object> successResponse = new HashMap<>();
            successResponse.put("code", "SUCCESS");
            successResponse.put("message", "成功");
            log.debug("successResponse:"+successResponse);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(successResponse);
                
        } catch (Exception e) {
            log.error("微信支付回调处理异常", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", "FAIL");
            errorResponse.put("message", "处理异常");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_JSON)
                .body(errorResponse);
        }
    }

    // 提交参数错误响应
    private ResponseEntity<Map<String, Object>> badRequest(String message) {
        // 记录错误信息
        log.debug("badRequest called with message: {}", message);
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
