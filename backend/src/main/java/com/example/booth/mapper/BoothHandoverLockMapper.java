package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.BoothHandoverLock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BoothHandoverLockMapper extends BaseMapper<BoothHandoverLock> {

    /**
     * 释放批次对卡座的占用（收口或撤回后调用）。
     */
    int deleteByBatchId(@Param("batchId") Long batchId);
}
