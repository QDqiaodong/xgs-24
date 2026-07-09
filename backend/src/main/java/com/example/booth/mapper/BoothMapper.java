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
}
