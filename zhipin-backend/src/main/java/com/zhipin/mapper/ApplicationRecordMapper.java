package com.zhipin.mapper;

import com.zhipin.entity.ApplicationRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface ApplicationRecordMapper {

    @Insert("INSERT INTO application_record (jobseeker_id, job_id, employer_id, created_at) " +
            "VALUES (#{jobseekerId, jdbcType=BIGINT}, #{jobId, jdbcType=BIGINT}, " +
            "#{employerId, jdbcType=BIGINT}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ApplicationRecord record);

    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS date, COUNT(*) AS count " +
            "FROM application_record " +
            "WHERE employer_id = #{employerId} " +
            "AND created_at >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d') " +
            "ORDER BY date ASC")
    @Results({
            @Result(column = "date", property = "date"),
            @Result(column = "count", property = "count")
    })
    List<Map<String, Object>> countDailyByEmployerId(@Param("employerId") Long employerId);
}
