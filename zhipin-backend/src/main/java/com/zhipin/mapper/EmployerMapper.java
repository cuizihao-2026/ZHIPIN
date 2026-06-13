package com.zhipin.mapper;

import com.zhipin.entity.Employer;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface EmployerMapper {

    @Select("SELECT * FROM employer WHERE phone = #{phone} AND deleted = 0")
    List<Employer> findByPhone(@Param("phone") String phone);

    @Select("SELECT * FROM employer WHERE phone = #{phone} AND deleted = 0")
    Employer findByPhoneSingle(@Param("phone") String phone);

    @Select("SELECT * FROM employer WHERE id = #{id} AND deleted = 0")
    Employer findById(@Param("id") Long id);

    @Insert("INSERT INTO employer (password, phone, company_name, credit_code, status, deleted, created_at, updated_at) " +
            "VALUES (#{password}, #{phone}, #{companyName}, #{creditCode}, #{status}, #{deleted}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Employer employer);

    @Update("UPDATE employer SET company_name = #{companyName}, credit_code = #{creditCode}, " +
            "industry = #{industry}, scale = #{scale}, city = #{city}, address = #{address}, " +
            "description = #{description}, contact_name = #{contactName}, " +
            "contact_position = #{contactPosition}, website = #{website}, logo = #{logo}, " +
            "phone = #{phone}, email = #{email}, avatar = #{avatar}, updated_at = NOW() WHERE id = #{id}")
    int update(Employer employer);

    @Update("UPDATE employer SET password = #{password}, updated_at = NOW() WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);
}
