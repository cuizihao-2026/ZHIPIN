package com.zhipin.mapper;

import com.zhipin.entity.Job;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface JobMapper {

    @Select("SELECT * FROM job WHERE id = #{id} AND deleted = 0")
    Job findById(@Param("id") Long id);

    @Select("SELECT * FROM job WHERE employer_id = #{employerId} AND deleted = 0 ORDER BY created_at DESC")
    List<Job> findByEmployerId(@Param("employerId") Long employerId);

    @Select("SELECT j.*, e.company_name, e.scale FROM job j " +
            "LEFT JOIN employer e ON j.employer_id = e.id " +
            "WHERE j.status = 1 AND j.deleted = 0 AND e.deleted = 0 " +
            "ORDER BY j.created_at DESC")
    @Results({
            @Result(column = "company_name", property = "companyName"),
            @Result(column = "scale", property = "companyScale")
    })
    List<Job> findPublished();

    @Select("<script>" +
            "SELECT j.*, e.company_name, e.scale FROM job j " +
            "LEFT JOIN employer e ON j.employer_id = e.id " +
            "WHERE j.status = 1 AND j.deleted = 0 AND e.deleted = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (j.title LIKE CONCAT('%', #{keyword}, '%') " +
            "OR j.skills LIKE CONCAT('%', #{keyword}, '%') " +
            "OR e.company_name LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "<if test='location != null and location != \"\"'>" +
            "AND j.location LIKE CONCAT('%', #{location}, '%') " +
            "</if>" +
            "<if test='experience != null and experience != \"\"'>" +
            "AND j.experience = #{experience} " +
            "</if>" +
            "<if test='minSalary != null'>" +
            "AND j.salary_min >= #{minSalary} " +
            "</if>" +
            "<if test='maxSalary != null'>" +
            "AND j.salary_max &lt;= #{maxSalary} " +
            "</if>" +
            "ORDER BY j.created_at DESC" +
            "</script>")
    @Results({
            @Result(column = "company_name", property = "companyName"),
            @Result(column = "scale", property = "companyScale")
    })
    List<Job> search(@Param("keyword") String keyword,
                     @Param("location") String location,
                     @Param("experience") String experience,
                     @Param("minSalary") Integer minSalary,
                     @Param("maxSalary") Integer maxSalary);

    @Insert("INSERT INTO job (employer_id, title, description, skills, experience, education, " +
            "salary_min, salary_max, location, status, deleted, created_at, updated_at) " +
            "VALUES (#{employerId}, #{title}, #{description}, #{skills}, #{experience}, #{education}, " +
            "#{salaryMin}, #{salaryMax}, #{location}, #{status}, #{deleted}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Job job);

    @Update("UPDATE job SET title = #{title}, description = #{description}, skills = #{skills}, " +
            "experience = #{experience}, education = #{education}, " +
            "salary_min = #{salaryMin}, salary_max = #{salaryMax}, location = #{location}, " +
            "status = #{status}, updated_at = NOW() WHERE id = #{id}")
    int update(Job job);

    @Update("UPDATE job SET status = 0, updated_at = NOW() WHERE id = #{id}")
    int takeDown(@Param("id") Long id);

    @Update("UPDATE job SET deleted = 1, updated_at = NOW() WHERE id = #{id}")
    int softDelete(@Param("id") Long id);

    @Select("<script>" +
            "SELECT j.*, e.company_name, e.scale FROM job j " +
            "LEFT JOIN employer e ON j.employer_id = e.id " +
            "WHERE j.status = 1 AND j.deleted = 0 AND e.deleted = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (j.title LIKE CONCAT('%', #{keyword}, '%') " +
            "OR j.skills LIKE CONCAT('%', #{keyword}, '%') " +
            "OR j.description LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "ORDER BY j.created_at DESC " +
            "LIMIT #{limit}" +
            "</script>")
    @Results({
            @Result(column = "company_name", property = "companyName"),
            @Result(column = "scale", property = "companyScale")
    })
    List<Job> findForAi(@Param("keyword") String keyword, @Param("limit") int limit);

    @Select("<script>" +
            "SELECT j.*, e.company_name, e.scale FROM job j " +
            "LEFT JOIN employer e ON j.employer_id = e.id " +
            "WHERE j.status = 1 AND j.deleted = 0 AND e.deleted = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (j.title LIKE CONCAT('%', #{keyword}, '%') " +
            "OR j.skills LIKE CONCAT('%', #{keyword}, '%') " +
            "OR j.description LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "<if test='location != null and location != \"\"'>" +
            "AND j.location LIKE CONCAT('%', #{location}, '%') " +
            "</if>" +
            "<if test='experience != null and experience != \"\"'>" +
            "AND j.experience = #{experience} " +
            "</if>" +
            "<if test='education != null and education != \"\"'>" +
            "AND j.education = #{education} " +
            "</if>" +
            "<if test='minSalary != null'>" +
            "AND j.salary_min &gt;= #{minSalary} " +
            "</if>" +
            "ORDER BY j.created_at DESC " +
            "LIMIT #{limit}" +
            "</script>")
    @Results({
            @Result(column = "company_name", property = "companyName"),
            @Result(column = "scale", property = "companyScale")
    })
    List<Job> searchForTool(@Param("keyword") String keyword,
                            @Param("location") String location,
                            @Param("experience") String experience,
                            @Param("education") String education,
                            @Param("minSalary") Integer minSalary,
                            @Param("limit") int limit);
}
