package com.zhipin.mapper;

import com.zhipin.entity.Jobseeker;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface JobseekerMapper {

    @Select("SELECT * FROM jobseeker WHERE phone = #{phone} AND deleted = 0")
    List<Jobseeker> findByPhone(@Param("phone") String phone);

    @Select("SELECT * FROM jobseeker WHERE phone = #{phone} AND deleted = 0")
    Jobseeker findByPhoneSingle(@Param("phone") String phone);

    @Select("SELECT * FROM jobseeker WHERE id = #{id} AND deleted = 0")
    Jobseeker findById(@Param("id") Long id);

    @Insert("INSERT INTO jobseeker (password, phone, nickname, gender, city, status, deleted, created_at, updated_at) " +
            "VALUES (#{password}, #{phone}, #{nickname}, #{gender}, #{city}, #{status}, #{deleted}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Jobseeker jobseeker);

    @Update("UPDATE jobseeker SET nickname = #{nickname}, gender = #{gender}, city = #{city}, " +
            "phone = #{phone}, email = #{email}, avatar = #{avatar}, bio = #{bio}, updated_at = NOW() WHERE id = #{id}")
    int update(Jobseeker jobseeker);

    @Update("UPDATE jobseeker SET password = #{password}, updated_at = NOW() WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);
}
