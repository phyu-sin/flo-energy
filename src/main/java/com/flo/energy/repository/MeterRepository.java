package com.flo.energy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.flo.energy.entity.MeterData;
import java.util.UUID;

public interface MeterRepository extends JpaRepository<MeterData, UUID> {
}