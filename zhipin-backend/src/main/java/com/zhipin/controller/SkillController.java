package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.entity.Skill;
import com.zhipin.mapper.SkillMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/skill")
public class SkillController {

    @Autowired
    private SkillMapper skillMapper;

    @GetMapping("/list")
    public Result<List<Skill>> list() {
        try {
            List<Skill> skills = skillMapper.findAllEnabled();
            return Result.success(skills);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/all")
    public Result<List<Skill>> all() {
        try {
            List<Skill> skills = skillMapper.findAll();
            return Result.success(skills);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
