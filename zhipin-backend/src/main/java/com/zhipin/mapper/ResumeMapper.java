package com.zhipin.mapper;

import com.zhipin.entity.Resume;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ResumeMapper {

    @Select("SELECT * FROM resume WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<Resume> findByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM resume WHERE id = #{id}")
    Resume findById(@Param("id") Long id);

    @Insert("INSERT INTO resume (user_id, original_filename, file_url, file_size, content, " +
            "name, email, phone, experience, summary, skills, status, created_at) " +
            "VALUES (#{userId}, #{originalFilename}, #{fileUrl}, #{fileSize}, #{content}, " +
            "#{name}, #{email}, #{phone}, #{experience}, #{summary}, #{skills}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Resume resume);

    @Delete("DELETE FROM resume WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Delete("DELETE FROM resume WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    @Update("UPDATE resume SET name = #{name}, email = #{email}, phone = #{phone}, " +
            "experience = #{experience}, summary = #{summary}, skills = #{skills}, content = #{content} " +
            "WHERE id = #{id}")
    int updateProfile(Resume resume);

    @Update("UPDATE resume SET content = #{content} WHERE id = #{id}")
    int updateContent(@Param("id") Long id, @Param("content") String content);
}
