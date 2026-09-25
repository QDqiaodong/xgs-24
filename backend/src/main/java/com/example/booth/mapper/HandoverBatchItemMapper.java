package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.HandoverBatchItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HandoverBatchItemMapper extends BaseMapper<HandoverBatchItem> {

    List<HandoverBatchItem> selectItemsByBatchId(@Param("batchId") Long batchId);

    HandoverBatchItem selectByIdForUpdate(@Param("id") Long id);

    /**
     * 原子条件提交核验结果：仅当单件仍为 PENDING 时生效。
     * 并发双人处理同一件时，只有第一次返回 1，其余返回 0 形成冲突提示。
     */
    int submitItemResult(@Param("id") Long id,
                         @Param("itemStatus") String itemStatus,
                         @Param("targetAreaId") Long targetAreaId,
                         @Param("rejectReason") String rejectReason,
                         @Param("operator") String operator);
}
