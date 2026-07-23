package com.aquaticmarket.service;

import com.aquaticmarket.dto.ProductDetailDTO;
import com.aquaticmarket.entity.ProductDetailSnapshot;
import java.util.List;
import java.util.Optional;

public interface ProductDetailSnapshotService {
    /**
     * 生成 ProductDetailDTO 快照并持久化，返回快照实体。
     * @param detailDTO 下单或修改时的产品详情
     * @param action    修改动作（create/update/delete/publish 等）
     * @param operator  操作者标识（支持多审批人员场景，不能为空）
     * @return 快照实体（包含ID、哈希、时间等）
     */
    ProductDetailSnapshot createSnapshot(ProductDetailDTO detailDTO, String action, String operator);

    /**
     * 根据 productId 查询快照列表（按自增ID倒序）。
     */
    List<ProductDetailSnapshot> listSnapshotsByProductId(Long productId);

    /**
     * 查询指定 productId 最近一个快照（按自增ID倒序取 Top 1）。
     */
    Optional<ProductDetailSnapshot> getLatestSnapshotByProductId(Long productId);

    /**
     * 引用计数与 pinned 维护（供订单等场景调用）。
     */
    void pinSnapshot(Long snapshotId);
    void unpinSnapshot(Long snapshotId);
    void incrementUsage(Long snapshotId);
    void decrementUsage(Long snapshotId);

    /**
     * 根据ID查询快照
     * @param id 快照ID
     * @return 快照实体，不存在时返回空
     */
    Optional<ProductDetailSnapshot> findById(Long id);
    
}