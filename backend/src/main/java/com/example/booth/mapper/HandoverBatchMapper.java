package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.HandoverBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HandoverBatchMapper extends BaseMapper<HandoverBatch> {

    /**
     * 行级锁定加载批次（SELECT ... FOR UPDATE），
     * 与单件行锁配合，保证“核验/撤回/收口”并发下只有一方推进状态。
     */
    HandoverBatch selectByIdForUpdate(@Param("id") Long id);

    /** 列表查询：按来源门店、目标门店、状态筛选，带门店名称与处理进度。 */
    List<HandoverBatch> selectBatchList(@Param("fromStoreId") Long fromStoreId,
                                        @Param("toStoreId") Long toStoreId,
                                        @Param("status") String status);

    /** 详情查询：带门店名称。 */
    HandoverBatch selectDetailById(@Param("id") Long id);
}
