package com.zhipin.mapper;

import com.zhipin.entity.JobApplication;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface JobApplicationMapper {

    @Select("SELECT * FROM job_application WHERE id = #{id} AND deleted = 0")
    JobApplication findById(@Param("id") Long id);

    @Select("SELECT ja.*, j.title, j.location, j.salary_min, j.salary_max, " +
            "e.company_name, e.scale " +
            "FROM job_application ja " +
            "LEFT JOIN job j ON ja.job_id = j.id " +
            "LEFT JOIN employer e ON ja.employer_id = e.id " +
            "WHERE ja.jobseeker_id = #{jobseekerId} AND ja.deleted = 0 " +
            "ORDER BY ja.created_at DESC")
    @Results({
            @Result(column = "title", property = "jobTitle"),
            @Result(column = "location", property = "jobLocation"),
            @Result(column = "salary_min", property = "jobSalaryMin"),
            @Result(column = "salary_max", property = "jobSalaryMax"),
            @Result(column = "company_name", property = "companyName"),
            @Result(column = "scale", property = "companyScale")
    })
    List<JobApplication> findByJobseekerId(@Param("jobseekerId") Long jobseekerId);

    @Select("SELECT ja.*, j.title, j.location, j.salary_min, j.salary_max, " +
            "r.name, r.phone, r.skills, r.experience, " +
            "r.original_filename AS resume_original_filename, r.file_url AS resume_file_url, r.content AS resume_content, " +
            "js.avatar " +
            "FROM job_application ja " +
            "LEFT JOIN job j ON ja.job_id = j.id " +
            "LEFT JOIN resume r ON ja.jobseeker_id = r.user_id " +
            "LEFT JOIN jobseeker js ON ja.jobseeker_id = js.id " +
            "WHERE ja.employer_id = #{employerId} AND ja.deleted = 0 " +
            "ORDER BY ja.created_at DESC")
    @Results({
            @Result(column = "title", property = "jobTitle"),
            @Result(column = "location", property = "jobLocation"),
            @Result(column = "salary_min", property = "jobSalaryMin"),
            @Result(column = "salary_max", property = "jobSalaryMax"),
            @Result(column = "name", property = "jobseekerName"),
            @Result(column = "phone", property = "jobseekerPhone"),
            @Result(column = "avatar", property = "jobseekerAvatar"),
            @Result(column = "resume_original_filename", property = "resumeOriginalFilename"),
            @Result(column = "resume_file_url", property = "resumeFileUrl"),
            @Result(column = "resume_content", property = "resumeContent"),
            @Result(column = "skills", property = "resumeSkills"),
            @Result(column = "experience", property = "resumeExperience")
    })
    List<JobApplication> findByEmployerId(@Param("employerId") Long employerId);

    @Select("SELECT ja.*, j.title, j.location, j.salary_min, j.salary_max, " +
            "r.name, r.phone, r.skills, r.experience, " +
            "r.original_filename AS resume_original_filename, r.file_url AS resume_file_url, r.content AS resume_content, " +
            "js.avatar " +
            "FROM job_application ja " +
            "LEFT JOIN job j ON ja.job_id = j.id " +
            "LEFT JOIN resume r ON ja.jobseeker_id = r.user_id " +
            "LEFT JOIN jobseeker js ON ja.jobseeker_id = js.id " +
            "WHERE ja.job_id = #{jobId} AND ja.deleted = 0 " +
            "ORDER BY ja.created_at DESC")
    @Results({
            @Result(column = "title", property = "jobTitle"),
            @Result(column = "location", property = "jobLocation"),
            @Result(column = "salary_min", property = "jobSalaryMin"),
            @Result(column = "salary_max", property = "jobSalaryMax"),
            @Result(column = "name", property = "jobseekerName"),
            @Result(column = "phone", property = "jobseekerPhone"),
            @Result(column = "avatar", property = "jobseekerAvatar"),
            @Result(column = "resume_original_filename", property = "resumeOriginalFilename"),
            @Result(column = "resume_file_url", property = "resumeFileUrl"),
            @Result(column = "resume_content", property = "resumeContent"),
            @Result(column = "skills", property = "resumeSkills"),
            @Result(column = "experience", property = "resumeExperience")
    })
    List<JobApplication> findByJobId(@Param("jobId") Long jobId);

    @Select("SELECT * FROM job_application " +
            "WHERE jobseeker_id = #{jobseekerId} AND job_id = #{jobId} AND deleted = 0")
    JobApplication findByJobseekerAndJob(@Param("jobseekerId") Long jobseekerId, @Param("jobId") Long jobId);

    @Insert("INSERT INTO job_application (jobseeker_id, job_id, employer_id, resume_id, " +
            "status, employer_note, interview_time, deleted, created_at, updated_at) " +
            "VALUES (#{jobseekerId, jdbcType=BIGINT}, #{jobId, jdbcType=BIGINT}, " +
            "#{employerId, jdbcType=BIGINT}, #{resumeId, jdbcType=BIGINT}, " +
            "#{status, jdbcType=INTEGER}, #{employerNote, jdbcType=VARCHAR}, " +
            "#{interviewTime, jdbcType=TIMESTAMP}, 0, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(JobApplication application);

    @Update("UPDATE job_application SET status = #{status}, employer_note = #{employerNote}, " +
            "interview_time = #{interviewTime}, updated_at = NOW() WHERE id = #{id}")
    int update(JobApplication application);

    @Update("UPDATE job_application SET status = #{status}, updated_at = NOW() WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Delete("DELETE FROM job_application WHERE id = #{id}")
    int softDelete(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM job_application WHERE employer_id = #{employerId} AND deleted = 0")
    long countByEmployerId(@Param("employerId") Long employerId);

    @Select("SELECT job_id, COUNT(*) AS count FROM job_application " +
            "WHERE employer_id = #{employerId} AND deleted = 0 " +
            "GROUP BY job_id")
    @Results({
            @Result(column = "job_id", property = "jobId"),
            @Result(column = "count", property = "count")
    })
    List<Map<String, Object>> countByEmployerIdGroupByJob(@Param("employerId") Long employerId);

    @Select("SELECT COUNT(*) FROM job_application WHERE employer_id = #{employerId} AND status = #{status} AND deleted = 0")
    long countByEmployerIdAndStatus(@Param("employerId") Long employerId, @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM job_application WHERE jobseeker_id = #{jobseekerId} AND deleted = 0")
    long countByJobseekerId(@Param("jobseekerId") Long jobseekerId);

    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS date, COUNT(*) AS count " +
            "FROM job_application " +
            "WHERE employer_id = #{employerId} AND deleted = 0 " +
            "AND created_at >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d') " +
            "ORDER BY date ASC")
    @Results({
            @Result(column = "date", property = "date"),
            @Result(column = "count", property = "count")
    })
    List<Map<String, Object>> countDailyByEmployerId(@Param("employerId") Long employerId);

    @Select("SELECT ja.*, j.title AS job_title, " +
            "r.name AS applicant_name, js.phone AS phone, r.email AS email " +
            "FROM job_application ja " +
            "LEFT JOIN job j ON ja.job_id = j.id " +
            "LEFT JOIN resume r ON ja.jobseeker_id = r.user_id " +
            "LEFT JOIN jobseeker js ON ja.jobseeker_id = js.id " +
            "WHERE ja.employer_id = #{employerId} AND ja.status = 3 AND ja.deleted = 0 " +
            "ORDER BY ja.interview_time DESC")
    @Results({
            @Result(column = "job_title", property = "jobTitle"),
            @Result(column = "applicant_name", property = "applicantName")
    })
    List<JobApplication> findInterviewCalendar(@Param("employerId") Long employerId);
}
