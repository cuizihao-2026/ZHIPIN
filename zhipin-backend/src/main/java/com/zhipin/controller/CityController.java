package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.entity.City;
import com.zhipin.mapper.CityMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/city")
public class CityController {

    @Autowired
    private CityMapper cityMapper;

    @GetMapping("/list")
    public Result<List<City>> list() {
        try {
            List<City> cities = cityMapper.findAllEnabled();
            return Result.success(cities);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/all")
    public Result<List<City>> all() {
        try {
            List<City> cities = cityMapper.findAll();
            return Result.success(cities);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
