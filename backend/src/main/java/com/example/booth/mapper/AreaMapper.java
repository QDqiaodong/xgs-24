package com.example.booth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.booth.entity.Area;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AreaMapper extends BaseMapper<Area> {
    List<Area> selectByStoreId(Long storeId);
}
