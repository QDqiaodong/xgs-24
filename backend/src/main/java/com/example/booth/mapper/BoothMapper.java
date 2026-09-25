package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.Booth;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BoothMapper extends BaseMapper<Booth> {
    List<Booth> selectWithNames(@Param("storeId") Long storeId, @Param("keyword") String keyword);

    Booth selectByBoothNo(@Param("boothNo") String boothNo);

    List<Booth> selectByStoreIds(@Param("storeIds") List<Long> storeIds);

    int countByStoreId(@Param("storeId") Long storeId);

    /** 按编号列表行级锁定卡座（InnoDB FOR UPDATE），发起批次时做占用/状态校验。 */
    List<Booth> selectByBoothNosForUpdate(@Param("boothNos") List<String> boothNos);

    /** 按ID列表行级锁定卡座（按 id 升序，保证多事务加锁顺序一致，避免死锁）。 */
    List<Booth> selectByIdsForUpdate(@Param("ids") List<Long> ids);
}
