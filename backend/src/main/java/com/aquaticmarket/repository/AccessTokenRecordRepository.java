package com.aquaticmarket.repository;

import com.aquaticmarket.entity.AccessTokenRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessTokenRecordRepository extends JpaRepository<AccessTokenRecord, Long> {
}