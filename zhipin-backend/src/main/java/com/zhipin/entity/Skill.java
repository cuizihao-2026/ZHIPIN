package com.zhipin.entity;

import lombok.Data;

@Data
public class Skill {

    private Long id;

    private String name;

    private Integer sortOrder;

    private Integer status;
}
