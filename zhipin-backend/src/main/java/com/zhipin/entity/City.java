package com.zhipin.entity;

import lombok.Data;

@Data
public class City {

    private Long id;

    private String name;

    private String province;

    private Integer sortOrder;

    private Integer status;
}
