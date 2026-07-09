package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.TransferRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TransferRecordMapper extends BaseMapper<TransferRecord> {
    List<TransferRecord> selectByBoothNo(@Param("boothNo") String boothNo);
    
    List<TransferRecord> selectByStoreId(@Param("storeId") Long storeId);
    
    List<TransferRecord> selectWithNames(@Param("boothNo") String boothNo, @Param("storeId") Long storeId);
}
