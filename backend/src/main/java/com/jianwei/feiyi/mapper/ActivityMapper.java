package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.Activity;

import java.util.List;

public interface ActivityMapper {
    List<Activity> findUpcoming();

    List<Activity> findAllActive();

    Activity findById(Long id);

    int decrementSeats(Long id);

    int incrementSeats(Long id);

    int countActive();
}
