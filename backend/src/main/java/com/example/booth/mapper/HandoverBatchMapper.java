package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.HandoverBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HandoverBatchMapper extends BaseMapper<HandoverBatch> {

    List<HandoverBatch> selectBatchList(@Param("fromStoreId") Long fromStoreId,
                                        @Param("toStoreId") Long toStoreId,
                                        @Param("status") String status);

    HandoverBatch selectDetailById(@Param("id") Long id);

    /**
     * 行级锁定批次记录（必须在事务内调用），串行化同批次的单件核验与撤回/收口。
     */
    HandoverBatch selectByIdForUpdate(@Param("id") Long id);

    /**
     * 条件收口：仅当批次仍为 PENDING 且每件均已处理时置为 FINISHED。
     * 通过受影响行数保证并发下只有一次收口成功（不会生成两份最终状态）。
     */
    int closeIfAllProcessed(@Param("id") Long id,
                            @Param("result") String result,
                            @Param("accepted") int accepted,
                            @Param("rejected") int rejected,
                            @Param("total") int total);

    /** 用单件实时结果刷新批次已处理/接收/拒收计数，保证列表件数始终是库内最新状态 */
    int updateProgress(@Param("id") Long id);
}
