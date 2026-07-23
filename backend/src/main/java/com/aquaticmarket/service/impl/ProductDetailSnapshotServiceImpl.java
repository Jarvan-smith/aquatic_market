package com.aquaticmarket.service.impl;

import com.aquaticmarket.dto.ProductDetailDTO;
import com.aquaticmarket.entity.ProductDetailSnapshot;
import com.aquaticmarket.repository.ProductDetailSnapshotRepository;
import com.aquaticmarket.service.ProductDetailSnapshotService;
import com.aquaticmarket.util.AESUtil;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Formatter;
import java.util.List;
import java.util.Optional;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductDetailSnapshotServiceImpl implements ProductDetailSnapshotService {

    private final ProductDetailSnapshotRepository snapshotRepository;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    // 允许的事件集合，保持与数据库注释一致
    private static final Set<String> ALLOWED_ACTIONS = new HashSet<>(Arrays.asList(
            "create", "update", "delete", "publish", "unpublish",
            "price_change", "inventory_change",
            "spec_add", "spec_update", "spec_remove",
            "image_add", "image_remove",
            "set_default_spec", "middle_lab_update"
    ));

    @Override
    public ProductDetailSnapshot createSnapshot(ProductDetailDTO detailDTO, String action, String operator) {
        if (detailDTO == null) {
            throw new IllegalArgumentException("detailDTO cannot be null");
        }
        if (detailDTO.getId() == null) {
            throw new IllegalArgumentException("detailDTO.id cannot be null");
        }
        // 解密 productId / roleId（DTO中为加密字符串）
        Long productId = Long.valueOf(AESUtil.decProductId(detailDTO.getId()));
        if(detailDTO.getRoleId() == null) {
            throw new RuntimeException("roleid is null");
        }
        Long roleId = AESUtil.decRoleId(detailDTO.getRoleId()) ;

        try {
            String json = objectMapper.writeValueAsString(detailDTO);
            // 规范化并校验 action；空值/非法值统一回落到 "update"
            String normalizedAction = action != null ? action.trim().toLowerCase() : null;
            String effectiveAction = (normalizedAction == null || normalizedAction.isEmpty() || !ALLOWED_ACTIONS.contains(normalizedAction))
                    ? "update" : normalizedAction;

            ProductDetailSnapshot entity = new ProductDetailSnapshot();
            entity.setProductId(productId);
            entity.setRoleId(roleId);
            entity.setEventAction(effectiveAction);
            entity.setSnapshotJson(json);
            entity.setCreatedAt(LocalDateTime.now());
            entity.setSnapshotHash(sha256Hex(json));
            // 新增字段默认值
            entity.setPinned(Boolean.FALSE);
            entity.setUsageCount(0);
            // 设置操作者：使用传入参数，若为空则回退为"system"
            String operatorName = (operator == null) ? null : operator.trim();
            if (operatorName == null || operatorName.isEmpty()) {
                operatorName = "system";
            }
            entity.setOperator(operatorName);

            ProductDetailSnapshot saved = snapshotRepository.save(entity);
            return saved;
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize ProductDetailDTO", e);
        }
    }

    @Override
    public List<ProductDetailSnapshot> listSnapshotsByProductId(Long productId) {
        if (productId == null) throw new IllegalArgumentException("productId cannot be null");
        return snapshotRepository.findByProductIdOrderByIdDesc(productId);
    }

    @Override
    public Optional<ProductDetailSnapshot> getLatestSnapshotByProductId(Long productId) {
        if (productId == null) throw new IllegalArgumentException("productId cannot be null");
        return snapshotRepository.findTopByProductIdOrderByIdDesc(productId);
    }

    @Override
    public void pinSnapshot(Long snapshotId) {
        if (snapshotId == null) throw new IllegalArgumentException("snapshotId cannot be null");
        snapshotRepository.pin(snapshotId);
    }

    @Override
    public void unpinSnapshot(Long snapshotId) {
        if (snapshotId == null) throw new IllegalArgumentException("snapshotId cannot be null");
        snapshotRepository.unpin(snapshotId);
    }

    @Override
    public void incrementUsage(Long snapshotId) {
        if (snapshotId == null) throw new IllegalArgumentException("snapshotId cannot be null");
        snapshotRepository.incrementUsage(snapshotId);
    }

    @Override
    public void decrementUsage(Long snapshotId) {
        if (snapshotId == null) throw new IllegalArgumentException("snapshotId cannot be null");
        snapshotRepository.decrementUsage(snapshotId);
    }

    @Override
    public Optional<ProductDetailSnapshot> findById(Long id) {
        if (id == null) throw new IllegalArgumentException("id cannot be null");
        return snapshotRepository.findById(id);
    }

    private String sha256Hex(String payload) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(payload.getBytes(StandardCharsets.UTF_8));
        try (Formatter formatter = new Formatter()) {
            for (byte b : digest) {
                formatter.format("%02x", b);
            }
            return formatter.toString();
        }
    }
}