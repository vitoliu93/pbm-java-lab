package com.pbm.order.vo;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PageVO<T> {

    private long total;
    private int pageNo;
    private int pageSize;
    private List<T> list;
}
