package com.zhipin.mapper;

import com.zhipin.entity.Skill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SkillMapper {

    @Select("SELECT id, name, sort_order, status FROM skill WHERE status = 1 ORDER BY sort_order ASC, id ASC")
    List<Skill> findAllEnabled();

    @Select("SELECT id, name, sort_order, status FROM skill ORDER BY sort_order ASC, id ASC")
    List<Skill> findAll();

    @Select("SELECT * FROM skill WHERE id = #{id}")
    Skill findById(Long id);

    @Select("SELECT * FROM skill WHERE name = #{name}")
    Skill findByName(String name);
}
