package com.zhipin.mapper;

import com.zhipin.entity.City;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CityMapper {

    @Select("SELECT id, name, province, sort_order, status FROM city WHERE status = 1 ORDER BY sort_order ASC, id ASC")
    List<City> findAllEnabled();

    @Select("SELECT id, name, province, sort_order, status FROM city ORDER BY sort_order ASC, id ASC")
    List<City> findAll();

    @Select("SELECT * FROM city WHERE id = #{id}")
    City findById(Long id);

    @Select("SELECT * FROM city WHERE name = #{name}")
    City findByName(String name);
}
