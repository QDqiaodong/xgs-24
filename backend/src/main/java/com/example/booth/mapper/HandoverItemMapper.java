package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.HandoverItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HandoverItemMapper extends BaseMapper<HandoverItem> {

    /** 行级锁定加载单件（SELECT ... FOR UPDATE）。 */
    HandoverItem selectByIdForUpdate(@Param("id") Long id);

    /** 锁定整个批次的单件行，按 id 排序（撤回、收口时使用）。 */
    List<HandoverItem> selectByBatchIdForUpdate(@Param("batchId") Long batchId);

    /** 详情/列表展示：按批次查全部单件，含快照、结果与名称。 */
    List<HandoverItem> selectItemsByBatchId(@Param("batchId") Long batchId);

    /** 单件追溯：按卡座编号查它参与过的批次单件。 */
    List<HandoverItem> selectByBoothNo(@Param("boothNo") String boothNo);
}
